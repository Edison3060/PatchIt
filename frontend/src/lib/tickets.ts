import { resolveApiBasePath } from '../api/health.ts';
import { getCsrf } from '../api/session.ts';

export const ticketStates = ['TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST', 'RESOLVED', 'RISK_ACCEPTED'] as const;
export type TicketState = typeof ticketStates[number];

export type BoardTicket = {
  ticketId: string;
  assetId: string;
  state: TicketState;
  revision: number;
  canStart: boolean;
  canViewDetails: boolean;
};

export type BoardSnapshot = { tickets: BoardTicket[]; truncated: boolean };

export class TicketRequestError extends Error {
  readonly status: number;

  constructor(status: number) {
    super('Ticket request unsuccessful');
    this.status = status;
  }
}

export function ticketUuid(value: unknown): value is string {
  return typeof value === 'string' && /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/.test(value);
}

function object(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Invalid ticket response');
  return value as Record<string, unknown>;
}

export function parseBoard(value: unknown): BoardSnapshot {
  const data = object(value);
  if (data.contractVersion !== 'resolve-ticket-board/0' || typeof data.truncated !== 'boolean'
    || !Array.isArray(data.tickets) || data.tickets.length > 100) throw new Error('Invalid board');
  const ids = new Set();
  const tickets = data.tickets.map((value: unknown): BoardTicket => {
    const row = object(value);
    if (!ticketUuid(row.ticketId) || ids.has(row.ticketId) || !ticketUuid(row.assetId)
      || !ticketStates.some(state => state === row.state) || typeof row.revision !== 'number'
      || !Number.isSafeInteger(row.revision) || row.revision < 0 || typeof row.canStart !== 'boolean'
      || typeof row.canViewDetails !== 'boolean'
      || (row.canStart && (row.state !== 'TRIAGE' || row.revision === Number.MAX_SAFE_INTEGER))) {
      throw new Error('Invalid board ticket');
    }
    ids.add(row.ticketId);
    return { ticketId: row.ticketId, assetId: row.assetId, state: row.state as TicketState,
      revision: row.revision, canStart: row.canStart, canViewDetails: row.canViewDetails };
  });
  return { tickets, truncated: data.truncated };
}

export async function loadBoard(base: string, signal: AbortSignal, fetcher: typeof fetch = fetch) {
  const response = await fetcher(`${resolveApiBasePath(base)}/tickets/board`, {
    headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', signal
  });
  if (!response.ok) throw new TicketRequestError(response.status);
  return parseBoard(await response.json());
}

export async function startTicket(base: string, ticket: BoardTicket, signal: AbortSignal,
  fetcher: typeof fetch = fetch, requestId = crypto.randomUUID()) {
  if (!ticket.canStart || ticket.state !== 'TRIAGE' || !ticketUuid(ticket.ticketId) || !ticketUuid(requestId)
    || !Number.isSafeInteger(ticket.revision) || ticket.revision < 0 || ticket.revision >= Number.MAX_SAFE_INTEGER) {
    throw new Error('Start work unavailable');
  }
  const csrf = await getCsrf(base, fetcher, signal);
  const response = await fetcher(`${resolveApiBasePath(base)}/tickets/${ticket.ticketId}/start`, {
    method: 'POST', headers: { [csrf.headerName]: csrf.token }, credentials: 'same-origin', cache: 'no-store', signal,
    body: new URLSearchParams({ contractVersion: 'resolve-ticket-start/0', requestId, expectedRevision: String(ticket.revision) })
  });
  if (response.status !== 204) throw new TicketRequestError(response.status);
}

const timelineKinds = ['TICKET_CREATED', 'TICKET_STATE_CHANGED', 'TICKET_ACTIVITY_ADDED',
  'WORK_NOTE', 'PROPOSED_FIX', 'ATTACHMENT_METADATA', 'RETEST_REQUESTED',
  'INDEPENDENT_VERIFICATION', 'RISK_EXCEPTION_RECORDED'] as const;

type TimelineKind = typeof timelineKinds[number];

export type TimelineEvent = {
  eventId: string;
  occurredAt: string;
  kind: TimelineKind;
  fromState: TicketState | null;
  toState: TicketState | null;
  noteText: string | null;
  attachmentName: string | null;
  attachmentSizeBytes: number | null;
  verificationOutcome: 'PASSED' | 'FAILED' | null;
};

export type TicketDetail = {
  ticket: {
    ticketId: string;
    assetId: string;
    assetLabel: string;
    state: TicketState;
    revision: number;
    sourceIssuer: string;
    sourceFindingId: string;
    sourceExportId: string;
    severity: string | null;
    sourceDueAt: string | null;
  };
  events: TimelineEvent[];
  nextBefore: string | null;
};

const instant = (value: unknown): value is string => typeof value === 'string'
  && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{1,9})?Z$/.test(value) && Number.isFinite(Date.parse(value));
const isState = (value: unknown): value is TicketState => ticketStates.some(state => state === value);
const bounded = (value: unknown, limit: number): value is string =>
  typeof value === 'string' && value.length > 0 && value.length <= limit;

export function parseTicketDetail(value: unknown, ticketId: string): TicketDetail {
  const data = object(value);
  const ticket = object(data.ticket);
  if (data.contractVersion !== 'resolve-ticket-detail/0' || !ticketUuid(ticket.ticketId)
    || ticket.ticketId !== ticketId || !ticketUuid(ticket.assetId) || !bounded(ticket.assetLabel, 400)
    || !isState(ticket.state) || typeof ticket.revision !== 'number' || !Number.isSafeInteger(ticket.revision)
    || ticket.revision < 0 || !bounded(ticket.sourceIssuer, 240) || !ticketUuid(ticket.sourceFindingId)
    || !ticketUuid(ticket.sourceExportId) || !(ticket.severity === null || typeof ticket.severity === 'string'
      && ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO'].includes(ticket.severity))
    || !(ticket.sourceDueAt === null || instant(ticket.sourceDueAt))
    || !(data.nextBefore === null || ticketUuid(data.nextBefore))
    || !Array.isArray(data.events) || data.events.length > 100) throw new Error('Invalid ticket details');

  const ids = new Set<string>();
  const events = data.events.map((value: unknown): TimelineEvent => {
    const event = object(value);
    const kind = timelineKinds.find(kind => kind === event.kind);
    const { eventId, occurredAt, fromState, toState, noteText, attachmentName, attachmentSizeBytes,
      verificationOutcome } = event;
    if (!ticketUuid(eventId) || ids.has(eventId) || !instant(occurredAt) || !kind
      || !(fromState === null || isState(fromState)) || !(toState === null || isState(toState))
      || !(noteText === null || bounded(noteText, 4000))
      || !(attachmentName === null || typeof attachmentName === 'string'
        && /^[A-Za-z0-9][A-Za-z0-9 ._()-]{0,199}$/.test(attachmentName))
      || !(attachmentSizeBytes === null || typeof attachmentSizeBytes === 'number'
        && Number.isInteger(attachmentSizeBytes) && attachmentSizeBytes > 0 && attachmentSizeBytes <= 10485760)
      || !(verificationOutcome === null || verificationOutcome === 'PASSED' || verificationOutcome === 'FAILED')
      || (kind === 'INDEPENDENT_VERIFICATION') !== (verificationOutcome !== null)
      || (kind === 'ATTACHMENT_METADATA') !== (attachmentName !== null && attachmentSizeBytes !== null)
      || (attachmentName === null) !== (attachmentSizeBytes === null)) throw new Error('Invalid audit event');
    ids.add(eventId);
    return { eventId, occurredAt, kind, fromState, toState, noteText, attachmentName, attachmentSizeBytes,
      verificationOutcome };
  });
  if (data.nextBefore !== null && (events.length !== 100 || events.at(-1)?.eventId !== data.nextBefore)) {
    throw new Error('Invalid audit page');
  }
  return { ticket: { ticketId: ticket.ticketId, assetId: ticket.assetId, assetLabel: ticket.assetLabel,
    state: ticket.state, revision: ticket.revision, sourceIssuer: ticket.sourceIssuer,
    sourceFindingId: ticket.sourceFindingId, sourceExportId: ticket.sourceExportId, severity: ticket.severity,
    sourceDueAt: ticket.sourceDueAt }, events, nextBefore: data.nextBefore };
}

export async function loadTicketDetail(base: string, ticketId: string, before: string | null,
  signal: AbortSignal, fetcher: typeof fetch = fetch) {
  if (!ticketUuid(ticketId) || (before !== null && !ticketUuid(before))) throw new Error('Invalid ticket reference');
  const query = before ? `?before=${before}` : '';
  const response = await fetcher(`${resolveApiBasePath(base)}/tickets/${ticketId}/detail${query}`, {
    headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', signal
  });
  if (!response.ok) throw new TicketRequestError(response.status);
  return parseTicketDetail(await response.json(), ticketId);
}
