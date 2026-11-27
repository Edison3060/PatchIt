import { resolveApiBasePath } from '../api/health.ts';
import { getCsrf } from '../api/session.ts';

export const ticketStates = ['TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST', 'RESOLVED', 'RISK_ACCEPTED'] as const;
type TicketState = typeof ticketStates[number];

export type BoardTicket = {
  ticketId: string;
  assetId: string;
  state: TicketState;
  revision: number;
  canStart: boolean;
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
  if (data.contractVersion !== 'patchit-ticket-board/0' || typeof data.truncated !== 'boolean'
    || !Array.isArray(data.tickets) || data.tickets.length > 100) throw new Error('Invalid board');
  const ids = new Set();
  const tickets = data.tickets.map((value: unknown): BoardTicket => {
    const row = object(value);
    if (!ticketUuid(row.ticketId) || ids.has(row.ticketId) || !ticketUuid(row.assetId)
      || !ticketStates.some(state => state === row.state) || typeof row.revision !== 'number'
      || !Number.isSafeInteger(row.revision) || row.revision < 0 || typeof row.canStart !== 'boolean'
      || (row.canStart && (row.state !== 'TRIAGE' || row.revision === Number.MAX_SAFE_INTEGER))) {
      throw new Error('Invalid board ticket');
    }
    ids.add(row.ticketId);
    return { ticketId: row.ticketId, assetId: row.assetId, state: row.state as TicketState,
      revision: row.revision, canStart: row.canStart };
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
    body: new URLSearchParams({ contractVersion: 'patchit-ticket-start/0', requestId, expectedRevision: String(ticket.revision) })
  });
  if (response.status !== 204) throw new TicketRequestError(response.status);
}
