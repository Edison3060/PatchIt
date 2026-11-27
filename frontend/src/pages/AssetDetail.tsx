import { useEffect, useRef, useState } from 'react';
import { loadAssetDetail } from '../lib/inventory';
import { TicketRequestError } from '../lib/tickets';

type Props = { base: string; assetId: string; onSessionInvalid: () => Promise<void>; onBack: () => void };

export default function AssetDetail({ base, assetId, onSessionInvalid, onBack }: Props) {
  const [data, setData] = useState<Awaited<ReturnType<typeof loadAssetDetail>>>();
  const [error, setError] = useState('');
  const heading = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    const controller = new AbortController();
    heading.current?.focus();
    void loadAssetDetail(base, assetId, controller.signal).then(result => {
      if (!controller.signal.aborted) setData(result);
    }).catch(failure => {
      if (controller.signal.aborted) return;
      if (failure instanceof TicketRequestError && [401, 403].includes(failure.status)) void onSessionInvalid();
      setError('Asset details are unavailable.');
    });
    return () => controller.abort();
  }, [assetId, base, onSessionInvalid]);

  return <section className="inventory-view" aria-labelledby="asset-detail-heading">
    <button type="button" onClick={onBack}>Back to asset inventory</button>
    <h2 id="asset-detail-heading" tabIndex={-1} ref={heading}>{data?.asset.displayLabel ?? 'Asset details'}</h2>
    {!data && !error && <p role="status">Loading asset details…</p>}
    {error && <p role="alert">{error}</p>}
    {data && <>
      <dl className="identity">
        <dt>Asset ID</dt><dd>{data.asset.assetId}</dd>
        <dt>External key</dt><dd>{data.externalKey ?? 'Unrecorded'}</dd>
        <dt>Owner principal</dt><dd>{data.asset.ownerPrincipalId}</dd>
        <dt>Owner team</dt><dd>{data.asset.ownerTeamId ?? 'Unassigned'}</dd>
        <dt>Ownership status</dt><dd>{data.asset.status?.toLowerCase() ?? 'Unrecorded'}</dd>
        <dt>Retirement</dt><dd>{data.asset.retired ? 'Retired' : 'Not retired'}</dd>
      </dl>
      <h3>Aliases</h3>
      {data.aliases.length ? <ul>{data.aliases.map(alias => <li key={alias}>{alias}</li>)}</ul> : <p>No aliases recorded.</p>}
      {data.moreAliases && <p>Showing the first 50 aliases.</p>}
      <h3>Findings on this asset</h3>
      {data.findings.length ? <ul>{data.findings.map(finding => <li key={finding.ticketId}>
        {finding.sourceIssuer} · {finding.sourceFindingId} · {finding.state.replaceAll('_', ' ')}
        {finding.reopened && ' · Reopened previously'}
      </li>)}</ul> : <p>No remediation tickets recorded.</p>}
      {data.moreFindings && <p>Showing the first 50 findings.</p>}
      <h3>Asset history</h3>
      {data.history.length ? <ul>{data.history.map((event, index) => <li key={index}>
        <time dateTime={event.occurredAt}>{event.occurredAt}</time> · {event.kind.replaceAll('_', ' ')}
        {event.teamId && ` · Team ${event.teamId}`}
      </li>)}</ul> : <p>No asset history recorded.</p>}
      {data.moreHistory && <p>Showing the latest 50 events.</p>}
    </>}
  </section>;
}
