import TicketBoard from './TicketBoard';
import type { AuthSession } from '../api/session.ts';

export type BoardProps = {
  base: string;
  session: AuthSession;
  onSessionInvalid: () => Promise<void>;
  onSignOut: () => Promise<void>;
  error: string;
};

export default function Board({ base, session, onSessionInvalid, onSignOut, error }: BoardProps) {
  return <section className="status" aria-labelledby="board-title">
    <h1 id="board-title">Remediation board</h1>
    <dl className="identity"><dt>Tenant ID</dt><dd>{session.tenantId}</dd><dt>Session role</dt><dd>{session.role.replaceAll('_', ' ')}</dd></dl>
    {error && <p role="alert">{error}</p>}
    <TicketBoard base={base} onSessionInvalid={onSessionInvalid} />
    <button type="button" onClick={() => { void onSignOut(); }}>Sign out</button>
  </section>;
}
