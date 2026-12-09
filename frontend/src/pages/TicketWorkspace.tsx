import { useCallback, useEffect, useState, type FormEvent } from 'react';
import {
  addTicketNote,
  getTicketDetail,
  listBoardTickets,
  resolveTicket,
  riskAcceptTicket,
  transitionTicket,
  type BoardTicketRow,
  type TicketDetailSnapshot,
} from '../api/client.ts';
import { AnimatedNumber } from '../components/AnimatedNumber.tsx';

type Props = {
  base: string;
  onNavigateImports: () => void;
};

const COLUMNS: Array<{ state: BoardTicketRow['state']; label: string }> = [
  { state: 'TRIAGE', label: 'Triage' },
  { state: 'IN_PROGRESS', label: 'In Progress' },
  { state: 'AWAITING_RETEST', label: 'Awaiting Retest' },
  { state: 'RESOLVED', label: 'Resolved' },
  { state: 'RISK_ACCEPTED', label: 'Risk Accepted' },
];

export default function TicketWorkspace({ base, onNavigateImports }: Props) {
  const [tickets, setTickets] = useState<BoardTicketRow[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detail, setDetail] = useState<TicketDetailSnapshot | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [noteText, setNoteText] = useState('');
  const [noteKind, setNoteKind] = useState<'WORK_NOTE' | 'PROPOSED_FIX'>('WORK_NOTE');
  const [riskReason, setRiskReason] = useState('');
  const [noteOpen, setNoteOpen] = useState(true);
  const [riskOpen, setRiskOpen] = useState(false);

  const loadBoard = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const rows = await listBoardTickets(base);
      setTickets(rows);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load tickets.');
    } finally {
      setLoading(false);
    }
  }, [base]);

  const loadDetail = useCallback(async (ticketId: string) => {
    try {
      const snap = await getTicketDetail(base, ticketId);
      setDetail(snap);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load ticket details.');
    }
  }, [base]);

  useEffect(() => {
    void loadBoard();
  }, [loadBoard]);

  useEffect(() => {
    if (selectedId) {
      void loadDetail(selectedId);
    } else {
      setDetail(null);
    }
  }, [selectedId, loadDetail]);

  async function handleTransition(fromState: BoardTicketRow['state'], toState: BoardTicketRow['state']) {
    if (!detail || busy) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await transitionTicket(base, detail.ticket.ticketId, {
        expectedRevision: detail.ticket.revision,
        fromState,
        toState,
      });
      setNotice(`Ticket moved to ${toState.replaceAll('_', ' ')}.`);
      await Promise.all([loadBoard(), loadDetail(detail.ticket.ticketId)]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to update ticket state.');
    } finally {
      setBusy(false);
    }
  }

  async function handleAddNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail || !noteText.trim() || busy) return;
    setBusy(true);
    setError('');
    try {
      await addTicketNote(base, detail.ticket.ticketId, { kind: noteKind, text: noteText.trim() });
      setNoteText('');
      setNotice('Activity recorded on ticket timeline.');
      await loadDetail(detail.ticket.ticketId);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to record note.');
    } finally {
      setBusy(false);
    }
  }

  async function handleResolve(outcome: 'PASSED' | 'FAILED') {
    if (!detail || busy) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await resolveTicket(base, detail.ticket.ticketId, {
        expectedRevision: detail.ticket.revision,
        outcome,
        note: outcome === 'PASSED' ? 'Verified remediated in production.' : 'Retest failed; returning to In Progress.',
      });
      setNotice(outcome === 'PASSED' ? 'Ticket verified and resolved.' : 'Ticket returned to In Progress.');
      await Promise.all([loadBoard(), loadDetail(detail.ticket.ticketId)]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to record verification.');
    } finally {
      setBusy(false);
    }
  }

  async function handleRiskAccept(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail || !riskReason.trim() || busy) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await riskAcceptTicket(base, detail.ticket.ticketId, {
        expectedRevision: detail.ticket.revision,
        reason: riskReason.trim(),
      });
      setRiskReason('');
      setNotice('Risk acceptance recorded.');
      await Promise.all([loadBoard(), loadDetail(detail.ticket.ticketId)]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to record risk acceptance.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <section className="panel">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <p className="eyebrow">REMEDIATION WORKFLOW</p>
            <div className="flex items-center gap-2.5">
              <h1 className="text-xl font-bold text-text-strong m-0">Remediation Board</h1>
              {!loading && (
                <span className="text-xs font-mono px-2 py-0.5 rounded-md bg-bg-inset text-text-muted">
                  <AnimatedNumber value={tickets.length} /> tickets
                </span>
              )}
            </div>
          </div>
          <button
            type="button"
            onClick={onNavigateImports}
            className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-hover"
          >
            + Import from Rescore
          </button>
        </div>

        {notice && <p role="status" className="notice-success text-sm mb-4">{notice}</p>}
        {error && <p role="alert" className="notice-error text-sm mb-4">{error}</p>}

        {loading ? (
          <p role="status" className="text-sm text-text-muted">Loading remediation tickets…</p>
        ) : tickets.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border-default p-8 text-center">
            <p className="text-sm font-medium text-text-strong mb-1">No remediation tickets yet</p>
            <p className="text-xs text-text-muted mb-4">
              Import a Rescore remediation bundle, link an asset, and create your first ticket.
            </p>
            <button
              type="button"
              onClick={onNavigateImports}
              className="px-4 py-2 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-hover"
            >
              Go to Imports
            </button>
          </div>
        ) : (
          <div className="grid gap-3 md:grid-cols-5">
            {COLUMNS.map(col => {
              const items = tickets.filter(t => t.state === col.state);
              return (
                <div key={col.state} className="rounded-xl border border-border-subtle bg-bg-app p-3 flex flex-col gap-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-text-strong">{col.label}</span>
                    <span className="text-[11px] font-mono px-1.5 py-0.5 rounded bg-bg-inset text-text-muted">
                      <AnimatedNumber value={items.length} />
                    </span>
                  </div>
                  {items.map(ticket => (
                    <button
                      key={ticket.ticketId}
                      type="button"
                      onClick={() => setSelectedId(prev => (prev === ticket.ticketId ? null : ticket.ticketId))}
                      aria-expanded={selectedId === ticket.ticketId}
                      className={`text-left rounded-lg border p-2.5 transition-colors ${
                        selectedId === ticket.ticketId
                          ? 'border-primary bg-primary-soft'
                          : 'border-border-subtle bg-bg-canvas hover:border-primary/50'
                      }`}
                    >
                      <div className="font-mono text-xs font-semibold text-text-strong">
                        #{ticket.ticketId.slice(0, 8)}
                      </div>
                      <div className="text-[11px] text-text-muted mt-0.5">
                        Asset {ticket.assetId.slice(0, 8)} · rev {ticket.revision}
                      </div>
                    </button>
                  ))}
                </div>
              );
            })}
          </div>
        )}
      </section>

      <div className="res-expand" data-open={Boolean(detail)}>
        <div>
          {detail && (
            <section className="panel">
              <div className="flex flex-wrap items-start justify-between gap-4 mb-5">
                <div>
                  <p className="eyebrow">TICKET DETAIL</p>
                  <h2 className="text-lg font-bold text-text-strong m-0">
                    {detail.ticket.assetLabel}{' '}
                    <span className="font-mono text-sm font-normal text-text-muted">
                      #{detail.ticket.ticketId.slice(0, 8)}
                    </span>
                  </h2>
                  <p className="text-xs text-text-muted mt-1 m-0">
                    State: <strong className="text-text-strong">{detail.ticket.state.replaceAll('_', ' ')}</strong> ·
                    Severity: <strong className="text-text-strong">{detail.ticket.severity ?? 'N/A'}</strong> ·
                    Source: <code className="font-mono">{detail.ticket.sourceIssuer}</code>
                    {detail.ticket.sourceDueAt
                      ? ` · SLA Due: ${new Date(detail.ticket.sourceDueAt).toLocaleString()}`
                      : ''}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  {detail.ticket.state === 'TRIAGE' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => { void handleTransition('TRIAGE', 'IN_PROGRESS'); }}
                      className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50"
                    >
                      Start Work
                    </button>
                  )}
                  {detail.ticket.state === 'IN_PROGRESS' && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => { void handleTransition('IN_PROGRESS', 'AWAITING_RETEST'); }}
                      className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-warning text-white hover:opacity-90 disabled:opacity-50"
                    >
                      Submit for Retest
                    </button>
                  )}
                  {detail.ticket.state === 'AWAITING_RETEST' && (
                    <>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => { void handleResolve('PASSED'); }}
                        className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-success text-white hover:opacity-90 disabled:opacity-50"
                      >
                        Verify &amp; Resolve
                      </button>
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => { void handleResolve('FAILED'); }}
                        className="px-3.5 py-2 rounded-lg text-xs font-semibold border border-danger text-danger hover:bg-danger-soft disabled:opacity-50"
                      >
                        Fail Retest
                      </button>
                    </>
                  )}
                </div>
              </div>

              <div className="grid gap-6 md:grid-cols-2">
                <div className="flex flex-col gap-4">
                  <div className="rounded-xl border border-border-subtle bg-bg-app p-4">
                    <button
                      type="button"
                      aria-expanded={noteOpen}
                      onClick={() => setNoteOpen(open => !open)}
                      className="w-full flex items-center justify-between gap-2 text-left text-sm font-semibold text-text-strong"
                    >
                      <span>Add Activity Note</span>
                      <span
                        aria-hidden="true"
                        className={`text-xs text-text-muted transition-transform duration-200 ${noteOpen ? 'rotate-180' : ''}`}
                      >
                        ▾
                      </span>
                    </button>
                    <div className="res-expand" data-open={noteOpen}>
                      <div>
                        <form onSubmit={(e) => { void handleAddNote(e); }} className="pt-3 flex flex-col gap-3">
                          <select
                            value={noteKind}
                            onChange={(e) => setNoteKind(e.target.value as 'WORK_NOTE' | 'PROPOSED_FIX')}
                            className="bg-bg-canvas border border-border-default rounded-lg px-3 py-1.5 text-xs text-text-strong"
                          >
                            <option value="WORK_NOTE">Work Note</option>
                            <option value="PROPOSED_FIX">Proposed Fix</option>
                          </select>
                          <textarea
                            rows={2}
                            required
                            value={noteText}
                            onChange={(e) => setNoteText(e.target.value)}
                            placeholder="Describe patch commit, PR, or verification steps…"
                            className="bg-bg-canvas border border-border-default rounded-lg px-3 py-2 text-sm text-text-strong"
                          />
                          <div className="flex justify-end">
                            <button
                              type="submit"
                              disabled={busy}
                              className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50"
                            >
                              Record Note
                            </button>
                          </div>
                        </form>
                      </div>
                    </div>
                  </div>

                  {detail.ticket.state !== 'RESOLVED' && detail.ticket.state !== 'RISK_ACCEPTED' && (
                    <div className="rounded-xl border border-border-subtle bg-bg-app p-4">
                      <button
                        type="button"
                        aria-expanded={riskOpen}
                        onClick={() => setRiskOpen(open => !open)}
                        className="w-full flex items-center justify-between gap-2 text-left text-sm font-semibold text-text-strong"
                      >
                        <span>Risk Acceptance</span>
                        <span
                          aria-hidden="true"
                          className={`text-xs text-text-muted transition-transform duration-200 ${riskOpen ? 'rotate-180' : ''}`}
                        >
                          ▾
                        </span>
                      </button>
                      <div className="res-expand" data-open={riskOpen}>
                        <div>
                          <form onSubmit={(e) => { void handleRiskAccept(e); }} className="pt-3 flex flex-col gap-3">
                            <input
                              required
                              value={riskReason}
                              onChange={(e) => setRiskReason(e.target.value)}
                              placeholder="Compensating controls & business justification"
                              className="bg-bg-canvas border border-border-default rounded-lg px-3 py-2 text-sm text-text-strong"
                            />
                            <div className="flex justify-end">
                              <button
                                type="submit"
                                disabled={busy}
                                className="px-3 py-1.5 rounded-lg text-xs font-semibold border border-warning text-warning hover:bg-warning-soft disabled:opacity-50"
                              >
                                Accept Risk
                              </button>
                            </div>
                          </form>
                        </div>
                      </div>
                    </div>
                  )}
                </div>

                <div className="rounded-xl border border-border-subtle bg-bg-app p-4">
                  <div className="flex items-center justify-between gap-2 mb-3">
                    <h3 className="text-sm font-semibold text-text-strong m-0">Audit Timeline</h3>
                    <span className="text-[11px] font-mono px-1.5 py-0.5 rounded bg-bg-inset text-text-muted">
                      <AnimatedNumber value={detail.events.length} />
                    </span>
                  </div>
                  <ul className="list-none p-0 m-0 flex flex-col gap-2.5">
                    {detail.events.map(ev => (
                      <li key={ev.eventId} className="rounded-lg bg-bg-canvas border border-border-subtle p-3 text-xs">
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-semibold text-text-strong">{ev.kind}</span>
                          <span className="text-text-muted">{new Date(ev.occurredAt).toLocaleString()}</span>
                        </div>
                        {ev.fromState && ev.toState && (
                          <p className="text-text-muted mt-1 mb-0">
                            {ev.fromState} → {ev.toState}
                          </p>
                        )}
                        {ev.noteText && <p className="text-text-default mt-1 mb-0">{ev.noteText}</p>}
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </section>
          )}
        </div>
      </div>
    </div>
  );
}
