import { resolveApiBasePath } from './health.ts';
import { getCsrf } from './session.ts';

export type ImportBatchRow = {
  importBatchId: string;
  sourceIssuer: string;
  sourceExportId: string;
  sourceSchemaVersion: string;
  recordCount: number;
  status: string;
  receivedAt: string | null;
};

export type StagedRecordRow = {
  importBatchId: string;
  sourceIssuer: string;
  sourceFindingId: string;
  assetRef: string;
  cvssVector: string;
  cvssScore: number;
  severity: string;
  dueAt: string | null;
  sourcePolicyVersion: string | null;
  linkedAssetId: string | null;
  linkedAssetLabel: string | null;
  ticketId: string | null;
  ticketState: string | null;
};

export type ImportsOverview = {
  batches: ImportBatchRow[];
  records: StagedRecordRow[];
};

export type AssetRow = {
  assetId: string;
  externalKey: string;
  displayLabel: string;
  environment: string;
  ownerTeamId: string | null;
  classification: string | null;
  status: string;
  retired: boolean;
  openTicketCount: number;
};

export type TeamRow = {
  teamId: string;
  teamName: string;
};

export type BoardTicketRow = {
  ticketId: string;
  assetId: string;
  state: 'TRIAGE' | 'IN_PROGRESS' | 'AWAITING_RETEST' | 'RESOLVED' | 'RISK_ACCEPTED';
  revision: number;
  canStart: boolean;
  canViewDetails: boolean;
};

export type TicketDetailSnapshot = {
  contractVersion: string;
  ticket: {
    ticketId: string;
    assetId: string;
    assetLabel: string;
    state: BoardTicketRow['state'];
    revision: number;
    sourceIssuer: string;
    sourceFindingId: string;
    sourceExportId: string;
    severity: string | null;
    sourceDueAt: string | null;
  };
  events: Array<{
    eventId: string;
    occurredAt: string;
    kind: string;
    fromState: string | null;
    toState: string | null;
    noteText: string | null;
    attachmentName: string | null;
    attachmentSizeBytes: number | null;
    verificationOutcome: string | null;
  }>;
  nextBefore: string | null;
};

async function apiError(response: Response, fallback: string): Promise<Error> {
  try {
    const data = (await response.json()) as { error?: string };
    if (data.error) return new Error(data.error);
  } catch {
    // ignore non-json error bodies
  }
  return new Error(`${fallback} (HTTP ${response.status})`);
}

async function postJson<T>(base: string, path: string, body: unknown, fallback: string): Promise<T> {
  const api = resolveApiBasePath(base);
  const csrf = await getCsrf(base, fetch);
  const response = await fetch(`${api}${path}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: typeof body === 'string' ? body : JSON.stringify(body),
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) throw await apiError(response, fallback);
  return (await response.json()) as T;
}

export async function listImports(base: string): Promise<ImportsOverview> {
  const api = resolveApiBasePath(base);
  const response = await fetch(`${api}/imports`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) throw await apiError(response, 'Unable to load imports');
  return (await response.json()) as ImportsOverview;
}

export async function uploadImportJson(base: string, rawJson: string) {
  return postJson<{
    importBatchId: string;
    stagedRecordCount: number;
    replayed: boolean;
    status: string;
  }>(base, '/imports', rawJson, 'Unable to import Rescore bundle');
}

export async function linkImportToAsset(
  base: string,
  importBatchId: string,
  payload: { assetId: string; sourceFindingId: string; assetRef: string },
) {
  return postJson(base, `/imports/${encodeURIComponent(importBatchId)}/link`, payload, 'Unable to link asset');
}

export async function listAssets(base: string): Promise<AssetRow[]> {
  const api = resolveApiBasePath(base);
  const response = await fetch(`${api}/assets/inventory`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) throw await apiError(response, 'Unable to load assets');
  const data = (await response.json()) as { assets?: AssetRow[] };
  return data.assets ?? [];
}

export async function listTeams(base: string): Promise<TeamRow[]> {
  const api = resolveApiBasePath(base);
  const response = await fetch(`${api}/assets/teams`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) return [];
  return (await response.json()) as TeamRow[];
}

export async function createAsset(
  base: string,
  payload: { externalKey: string; displayLabel: string; environment: string; ownerTeamId?: string; classification?: string },
) {
  return postJson<{ assetId: string; externalKey: string; displayLabel: string }>(
    base,
    '/assets',
    payload,
    'Unable to enroll asset',
  );
}

export async function addAssetAlias(base: string, assetId: string, alias: string) {
  return postJson(base, `/assets/${encodeURIComponent(assetId)}/aliases`, { alias }, 'Unable to add alias');
}

export async function retireAsset(base: string, assetId: string, reason: string) {
  return postJson(base, `/assets/${encodeURIComponent(assetId)}/retire`, { reason }, 'Unable to retire asset');
}

export async function listBoardTickets(base: string): Promise<BoardTicketRow[]> {
  const api = resolveApiBasePath(base);
  const response = await fetch(`${api}/tickets/board`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) throw await apiError(response, 'Unable to load remediation board');
  const data = (await response.json()) as { tickets?: BoardTicketRow[] };
  return data.tickets ?? [];
}

export async function getTicketDetail(base: string, ticketId: string): Promise<TicketDetailSnapshot> {
  const api = resolveApiBasePath(base);
  const response = await fetch(`${api}/tickets/${encodeURIComponent(ticketId)}/detail`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!response.ok) throw await apiError(response, 'Unable to load ticket details');
  return (await response.json()) as TicketDetailSnapshot;
}

export async function createTicket(
  base: string,
  payload: { assetId: string; importBatchId: string; sourceFindingId: string; assetRef: string },
) {
  return postJson<{ ticketId: string; state: string }>(base, '/tickets', payload, 'Unable to create ticket');
}

export async function transitionTicket(
  base: string,
  ticketId: string,
  payload: { expectedRevision: number; fromState: BoardTicketRow['state']; toState: BoardTicketRow['state'] },
) {
  return postJson(base, `/tickets/${encodeURIComponent(ticketId)}/transition`, payload, 'Unable to transition ticket');
}

export async function addTicketNote(
  base: string,
  ticketId: string,
  payload: { kind: 'WORK_NOTE' | 'PROPOSED_FIX'; text: string },
) {
  return postJson(base, `/tickets/${encodeURIComponent(ticketId)}/notes`, payload, 'Unable to add ticket note');
}

export async function resolveTicket(
  base: string,
  ticketId: string,
  payload: { expectedRevision: number; outcome: 'PASSED' | 'FAILED'; note?: string },
) {
  return postJson(base, `/tickets/${encodeURIComponent(ticketId)}/resolve`, payload, 'Unable to record verification');
}

export async function riskAcceptTicket(
  base: string,
  ticketId: string,
  payload: { expectedRevision: number; reason: string },
) {
  return postJson(base, `/tickets/${encodeURIComponent(ticketId)}/risk-accept`, payload, 'Unable to accept risk');
}

export function postureExportUrl(base: string, month: string): string {
  return `${resolveApiBasePath(base)}/posture/export?month=${encodeURIComponent(month)}`;
}
