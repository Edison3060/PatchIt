import { useCallback, useEffect, useRef, useState } from 'react';
import TicketDetail from './TicketDetail';
import { loadBoard, startTicket, TicketRequestError, ticketStates, type BoardSnapshot, type BoardTicket } from '../lib/tickets';

const labels = {
  TRIAGE: 'Triage', IN_PROGRESS: 'In progress', AWAITING_RETEST: 'Awaiting retest',
  RESOLVED: 'Resolved', RISK_ACCEPTED: 'Risk accepted'
};

type Props = { base: string; onSessionInvalid: () => Promise<void> };

export default function TicketBoard({ base, onSessionInvalid }: Props) {
  const [selected, setSelected] = useState<string>();
  const [snapshot, setSnapshot] = useState<BoardSnapshot>();
  const [busy, setBusy] = useState(true);
  const [stale, setStale] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const operation = useRef<AbortController | null>(null);
  const heading = useRef<HTMLHeadingElement>(null);

  const synchronize = useCallback(async (controller: AbortController) => {
    try {
      const fresh = await loadBoard(base, controller.signal);
      if (controller.signal.aborted) return false;
      setSnapshot(fresh);
      setStale(false);
      return true;
    } catch (failure) {
      if (controller.signal.aborted) return false;
      setStale(true);
      if (failure instanceof TicketRequestError && [401, 403, 404].includes(failure.status)) {
        setSnapshot(undefined);
        if (failure.status === 401 || failure.status === 403) void onSessionInvalid();
      }
      setError(failure instanceof TicketRequestError && failure.status === 404
        ? 'Ticket board preview is unavailable.'
        : 'Ticket board unavailable. Refresh to check the current status.');
      return false;
    }
  }, [base, onSessionInvalid]);

  const refresh = useCallback(async () => {
    if (operation.current) return;
    const controller = new AbortController();
    operation.current = controller;
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await synchronize(controller);
    } finally {
      if (operation.current === controller) {
        operation.current = null;
        setBusy(false);
      }
    }
  }, [synchronize]);

  useEffect(() => {
    void refresh();
    return () => { operation.current?.abort(); operation.current = null; };
  }, [refresh]);

  async function start(ticket: BoardTicket) {
    if (operation.current || stale) return;
    const controller = new AbortController();
    operation.current = controller;
    setBusy(true);
    setError('');
    setMessage('');
    let failure = '';
    try {
      await startTicket(base, ticket, controller.signal);
    } catch (error) {
      if (controller.signal.aborted) return;
      if (error instanceof TicketRequestError && error.status === 401) {
        setSnapshot(undefined);
        operation.current = null;
        void onSessionInvalid();
        return;
      }
      failure = error instanceof TicketRequestError && error.status === 409
        ? 'The ticket changed. Review its current status.'
        : 'The change could not be confirmed. Review the current status before retrying.';
    }
    const synchronized = await synchronize(controller);
    if (controller.signal.aborted) return;
    operation.current = null;
    setBusy(false);
    if (failure && synchronized) setError(failure);
    if (!failure && synchronized) setMessage('Work started. The board has been refreshed.');
    heading.current?.focus();
  }

  if (selected) return <TicketDetail key={selected} base={base} ticketId={selected}
    onSessionInvalid={onSessionInvalid} onBack={() => {
      setSelected(undefined);
      requestAnimationFrame(() => heading.current?.focus());
      void refresh();
    }} />;

  return <section aria-labelledby="tickets-heading">
    <h2 id="tickets-heading" tabIndex={-1} ref={heading}>Tickets</h2>
    <button type="button" onClick={() => { void refresh(); }} disabled={busy}>Refresh tickets</button>
    <p role="status">{busy ? 'Checking ticket status…' : message}</p>
    {error && <p role="alert">{error}</p>}
    {snapshot?.truncated && <p>Showing the first 100 tickets.</p>}
    {snapshot && <div className="ticket-columns">
      {ticketStates.map(state => <section key={state} aria-labelledby={`ticket-column-${state}`}>
        <h3 id={`ticket-column-${state}`}>{labels[state]}</h3>
        <ul>
          {snapshot.tickets.filter(ticket => ticket.state === state).map(ticket => <li key={ticket.ticketId}>
            <p>Ticket {ticket.ticketId}</p><p>Asset {ticket.assetId}</p>
            {ticket.canStart && <button type="button" disabled={busy || stale}
              aria-label={`Start work on ticket ${ticket.ticketId}`}
              onClick={() => { void start(ticket); }}>Start work</button>}
            {ticket.canViewDetails && <button type="button" disabled={busy || stale}
              aria-label={`View details for ticket ${ticket.ticketId}`}
              onClick={() => setSelected(ticket.ticketId)}>Details</button>}
          </li>)}
        </ul>
      </section>)}
    </div>}
  </section>;
}
