import { useCallback, useEffect, useRef, useState } from 'react';
import TicketTimeline from '../components/TicketTimeline';
import { loadTicketDetail, TicketRequestError, type TicketDetail as Detail } from '../lib/tickets';
import SlaDeadline from './SlaDeadline';

type Props = {
  base: string;
  ticketId: string;
  onBack: () => void;
  onSessionInvalid: () => Promise<void>;
};

export default function TicketDetail({ base, ticketId, onBack, onSessionInvalid }: Props) {
  const [detail, setDetail] = useState<Detail>();
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState('');
  const heading = useRef<HTMLHeadingElement>(null);
  const operation = useRef<AbortController | null>(null);

  const load = useCallback(async (before: string | null) => {
    if (operation.current) return;
    const controller = new AbortController();
    operation.current = controller;
    setBusy(true);
    setError('');
    try {
      const page = await loadTicketDetail(base, ticketId, before, controller.signal);
      if (controller.signal.aborted) return;
      setDetail(prior => before && prior ? { ...page, events: [...prior.events, ...page.events] } : page);
    } catch (failure) {
      if (controller.signal.aborted) return;
      if (failure instanceof TicketRequestError && [401, 403, 404].includes(failure.status)) {
        setDetail(undefined);
        if (failure.status === 401 || failure.status === 403) void onSessionInvalid();
      }
      setError('Ticket details are unavailable. Return to the board and try again.');
    } finally {
      if (operation.current === controller) {
        operation.current = null;
        setBusy(false);
      }
    }
  }, [base, ticketId, onSessionInvalid]);

  useEffect(() => {
    heading.current?.focus();
    void load(null);
    return () => { operation.current?.abort(); operation.current = null; };
  }, [load]);

  return <section aria-labelledby="ticket-detail-title">
    <h2 id="ticket-detail-title" tabIndex={-1} ref={heading}>Ticket details</h2>
    <button type="button" onClick={onBack}>Back to tickets</button>
    {busy && <p role="status">Loading ticket history…</p>}
    {error && <p role="alert">{error}</p>}
    {detail && <>
      <dl className="identity">
        <dt>Ticket</dt><dd>{detail.ticket.ticketId}</dd>
        <dt>Asset</dt><dd>{detail.ticket.assetLabel} ({detail.ticket.assetId})</dd>
        <dt>State</dt><dd>{detail.ticket.state.replaceAll('_', ' ')}</dd>
        <dt>Severity</dt><dd>{detail.ticket.severity ?? 'Unknown'}</dd>
        <dt>Imported SLA deadline</dt><dd><SlaDeadline dueAt={detail.ticket.sourceDueAt}
          locale={navigator.language} timeZone={Intl.DateTimeFormat().resolvedOptions().timeZone} /></dd>
        <dt>Source issuer</dt><dd>{detail.ticket.sourceIssuer}</dd>
        <dt>Source finding</dt><dd>{detail.ticket.sourceFindingId}</dd>
        <dt>Source export</dt><dd>{detail.ticket.sourceExportId}</dd>
      </dl>
      <details className="risk-disclosure">
        <summary>Risk acceptance</summary>
        <p>Risk acceptance requires an authorized review. Recorded decisions appear in the ticket audit.</p>
      </details>
      <TicketTimeline events={detail.events} />
      {detail.nextBefore && <button type="button" disabled={busy}
        onClick={() => { void load(detail.nextBefore); }}>Load older audit events</button>}
    </>}
  </section>;
}
