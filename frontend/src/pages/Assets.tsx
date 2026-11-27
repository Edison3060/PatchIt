import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { defaultFilters, loadAssets, type InventoryFilters } from '../lib/inventory';
import { TicketRequestError, ticketStates, ticketUuid } from '../lib/tickets';
import AssetDetail from './AssetDetail';

type Props = { base: string; onSessionInvalid: () => Promise<void>; onBack: () => void };

export default function Assets({ base, onSessionInvalid, onBack }: Props) {
  const [draft, setDraft] = useState(defaultFilters);
  const [applied, setApplied] = useState(defaultFilters);
  const [page, setPage] = useState<Awaited<ReturnType<typeof loadAssets>>>();
  const [selected, setSelected] = useState<string>();
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState('');
  const request = useRef<AbortController | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);

  const load = useCallback(async (filters: InventoryFilters, cursor: string | null) => {
    request.current?.abort();
    const controller = new AbortController();
    request.current = controller;
    setPage(undefined);
    setBusy(true);
    setError('');
    try {
      const result = await loadAssets(base, filters, cursor, controller.signal);
      if (!controller.signal.aborted) setPage(result);
    } catch (failure) {
      if (controller.signal.aborted) return;
      const status = failure instanceof TicketRequestError ? failure.status : null;
      if (status === 401 || status === 403) void onSessionInvalid();
      setError(status === 409 ? 'These results changed. Apply filters to start over.'
        : status === 404 ? 'Asset inventory preview is unavailable.'
          : 'Asset inventory could not be loaded. Apply filters to try again.');
    } finally {
      if (!controller.signal.aborted) setBusy(false);
    }
  }, [base, onSessionInvalid]);

  useEffect(() => {
    heading.current?.focus();
    void load(defaultFilters, null);
    return () => request.current?.abort();
  }, [load]);

  function apply(event: FormEvent) {
    event.preventDefault();
    const filters = { ...draft, team: draft.team.trim().toLowerCase() };
    if (filters.team && !ticketUuid(filters.team)) {
      setError('Enter a valid owner team ID.');
      return;
    }
    setApplied(filters);
    void load(filters, null);
  }

  if (selected) return <AssetDetail base={base} assetId={selected} onSessionInvalid={onSessionInvalid}
    onBack={() => { setSelected(undefined); requestAnimationFrame(() => heading.current?.focus()); }} />;

  return <section className="inventory-view" aria-labelledby="inventory-heading">
    <button type="button" onClick={onBack}>Back to tickets</button>
    <h2 id="inventory-heading" tabIndex={-1} ref={heading}>Asset inventory</h2>
    <form onSubmit={apply}>
      <label htmlFor="asset-search">Search assets</label>
      <input id="asset-search" value={draft.q} maxLength={120} onChange={event => setDraft({ ...draft, q: event.target.value })} />
      <label htmlFor="asset-team">Owner team ID</label>
      <input id="asset-team" value={draft.team} maxLength={36} onChange={event => setDraft({ ...draft, team: event.target.value })} />
      <label htmlFor="asset-state">Ticket state</label>
      <select id="asset-state" value={draft.state} onChange={event => setDraft({ ...draft, state: event.target.value as InventoryFilters['state'] })}>
        <option value="">Any state</option>
        {ticketStates.map(state => <option key={state} value={state}>{state.replaceAll('_', ' ')}</option>)}
      </select>
      <button type="submit" disabled={busy}>Apply filters</button>
    </form>
    <p role="status">{busy ? 'Loading asset inventory…' : page ? `${page.total} matching assets` : ''}</p>
    {error && <p role="alert">{error}</p>}
    {page && <ul>{page.assets.map(asset => <li key={asset.assetId}>
      <button type="button" onClick={() => setSelected(asset.assetId)}>{asset.displayLabel}</button>
      <p>{asset.assetId} · {asset.retired ? 'Retired' : asset.status ? asset.status.toLowerCase() : 'Status unrecorded'}</p>
      <p>Owner team {asset.ownerTeamId ?? 'unassigned'}</p>
    </li>)}</ul>}
    {page?.nextCursor && <button type="button" onClick={() => { heading.current?.focus(); void load(applied, page.nextCursor); }}>Next assets</button>}
  </section>;
}
