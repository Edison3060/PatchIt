import { resolveApiBasePath } from '../api/health.ts';
import { parseBoard, TicketRequestError, ticketStates, ticketUuid, type TicketState } from './tickets.ts';

export type InventoryFilters = { q: string; team: string; state: TicketState | ''; order: 'ASC' | 'DESC' };
export const defaultFilters: InventoryFilters = { q: '', team: '', state: '', order: 'ASC' };

type Asset = { assetId: string; displayLabel: string; ownerPrincipalId: string; ownerTeamId: string | null;
  status: 'ACTIVE' | 'INACTIVE' | null; retired: boolean };

const validCursor = (value: unknown): value is string =>
  typeof value === 'string' && /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}\.[a-f0-9]{64}$/.test(value);

function object(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Invalid inventory response');
  return value as Record<string, unknown>;
}

function text(value: unknown, limit: number): value is string {
  return typeof value === 'string' && value.length > 0 && value.length <= limit;
}

function asset(value: unknown): Asset {
  const { assetId, displayLabel, ownerPrincipalId, ownerTeamId, status, retired } = object(value);
  if (!ticketUuid(assetId) || !text(displayLabel, 400) || !ticketUuid(ownerPrincipalId)
    || !(ownerTeamId === null || ticketUuid(ownerTeamId))
    || !(status === null || status === 'ACTIVE' || status === 'INACTIVE')
    || (ownerTeamId === null) !== (status === null) || typeof retired !== 'boolean') {
    throw new Error('Invalid asset');
  }
  return { assetId, displayLabel, ownerPrincipalId, ownerTeamId, status, retired };
}

export function parseInventory(value: unknown) {
  const { contractVersion, assets, total, nextCursor } = object(value);
  if (contractVersion !== 'patchit-asset-inventory/0' || !Array.isArray(assets) || assets.length > 25
    || typeof total !== 'number' || !Number.isSafeInteger(total) || total < assets.length
    || !(nextCursor === null || validCursor(nextCursor))) throw new Error('Invalid asset page');
  const rows = assets.map(asset);
  if (new Set(rows.map(row => row.assetId)).size !== rows.length
    || (nextCursor !== null && (rows.length !== 25 || total <= rows.length
      || nextCursor.slice(0, 36) !== rows.at(-1)?.assetId))) throw new Error('Invalid asset page');
  return { assets: rows, total, nextCursor };
}

export function parseAssetDetail(value: unknown, expectedId: string) {
  const data = object(value);
  const summary = asset(data.asset);
  const { externalKey, aliases, findings, history, moreAliases, moreFindings, moreHistory } = data;
  if (data.contractVersion !== 'patchit-asset-detail/0' || summary.assetId !== expectedId
    || !(externalKey === null || text(externalKey, 120))
    || !Array.isArray(aliases) || aliases.length > 50 || !Array.isArray(findings) || findings.length > 50
    || !Array.isArray(history) || history.length > 50 || typeof moreAliases !== 'boolean'
    || typeof moreFindings !== 'boolean' || typeof moreHistory !== 'boolean') throw new Error('Invalid asset details');

  const aliasRows = aliases.map((alias: unknown) => {
    if (typeof alias !== 'string' || !/^[a-z0-9][a-z0-9._:-]{0,119}$/.test(alias)) {
      throw new Error('Invalid asset alias');
    }
    return alias;
  });
  const findingRows = findings.map((item: unknown) => {
    const { ticketId, sourceIssuer, sourceFindingId, state, reopened } = object(item);
    const parsedState = ticketStates.find(status => status === state);
    if (!ticketUuid(ticketId) || !text(sourceIssuer, 240) || !ticketUuid(sourceFindingId)
      || !parsedState || typeof reopened !== 'boolean') throw new Error('Invalid asset finding');
    return { ticketId, sourceIssuer, sourceFindingId, state: parsedState, reopened };
  });
  const historyRows = history.map((item: unknown) => {
    const { kind, occurredAt, teamId } = object(item);
    if (typeof kind !== 'string' || !['CREATED', 'ALIAS_ADDED', 'RENAMED', 'OWNERSHIP_CHANGED', 'RETIRED'].includes(kind)
      || typeof occurredAt !== 'string' || !occurredAt.endsWith('Z') || !Number.isFinite(Date.parse(occurredAt))
      || (kind === 'OWNERSHIP_CHANGED' ? !ticketUuid(teamId) : teamId !== null)) throw new Error('Invalid asset history');
    return { kind, occurredAt, teamId: teamId as string | null };
  });
  if (new Set(aliasRows).size !== aliasRows.length
    || new Set(findingRows.map(row => row.ticketId)).size !== findingRows.length
    || (moreAliases && aliasRows.length !== 50) || (moreFindings && findingRows.length !== 50)
    || (moreHistory && historyRows.length !== 50)) throw new Error('Invalid asset details');
  return { asset: summary, externalKey, aliases: aliasRows, findings: findingRows, history: historyRows,
    moreAliases, moreFindings, moreHistory };
}

export function inventoryParams(filters: InventoryFilters, cursor: string | null) {
  if (filters.q.length > 120 || /\p{Cc}/u.test(filters.q) || (filters.team && !ticketUuid(filters.team))
    || (filters.state && !ticketStates.includes(filters.state)) || !['ASC', 'DESC'].includes(filters.order)
    || (cursor !== null && !validCursor(cursor))) throw new Error('Invalid inventory filters');
  const params = new URLSearchParams({ order: filters.order });
  if (filters.q.trim()) params.set('q', filters.q.trim());
  if (filters.team) params.set('team', filters.team);
  if (filters.state) params.set('state', filters.state);
  if (cursor) params.set('cursor', cursor);
  return params;
}

async function request(base: string, path: string, signal: AbortSignal, fetcher: typeof fetch) {
  const response = await fetcher(`${resolveApiBasePath(base)}${path}`, {
    headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', signal
  });
  if (!response.ok) throw new TicketRequestError(response.status);
  return response.json() as Promise<unknown>;
}

export async function loadAssets(base: string, filters: InventoryFilters, cursor: string | null,
  signal: AbortSignal, fetcher: typeof fetch = fetch) {
  return parseInventory(await request(base, `/assets/inventory?${inventoryParams(filters, cursor)}`, signal, fetcher));
}

export async function loadAssetDetail(base: string, id: string, signal: AbortSignal, fetcher: typeof fetch = fetch) {
  if (!ticketUuid(id)) throw new Error('Invalid asset identity');
  return parseAssetDetail(await request(base, `/assets/${id}/inventory-detail`, signal, fetcher), id);
}

export function parseTicketSearch(value: unknown) {
  const { contractVersion, tickets, total, nextCursor } = object(value);
  if (contractVersion !== 'patchit-ticket-search/0' || !Array.isArray(tickets) || tickets.length > 25
    || typeof total !== 'number' || !Number.isSafeInteger(total) || total < tickets.length
    || !(nextCursor === null || validCursor(nextCursor))) throw new Error('Invalid ticket search page');
  const { tickets: rows } = parseBoard({ contractVersion: 'patchit-ticket-board/0', tickets, truncated: false });
  if (nextCursor !== null && (rows.length !== 25 || total <= rows.length
    || nextCursor.slice(0, 36) !== rows.at(-1)?.ticketId)) throw new Error('Invalid ticket search cursor');
  return { tickets: rows, total, nextCursor };
}

export async function loadTicketSearch(base: string, filters: InventoryFilters, cursor: string | null,
  signal: AbortSignal, fetcher: typeof fetch = fetch) {
  return parseTicketSearch(await request(base, `/tickets/board/search?${inventoryParams(filters, cursor)}`, signal, fetcher));
}
