import type { AuthSession } from '../api/session.ts';

export type BoardProps = {
  session: AuthSession;
  onSignOut: () => Promise<void>;
  error: string;
};

export default function Board({ session, onSignOut, error }: BoardProps) {
  return <section className="status" aria-labelledby="board-title">
    <h1 id="board-title">Remediation board</h1>
    <p>Authenticated tenant workspace. Asset and ticket boards are not enabled until server authorization and phase acceptance are verified.</p>
    <dl className="identity"><dt>Tenant ID</dt><dd>{session.tenantId}</dd><dt>Session role</dt><dd>{session.role.replaceAll('_', ' ')}</dd></dl>
    {error && <p role="alert">{error}</p>}
    <button type="button" onClick={() => { void onSignOut(); }}>Sign out</button>
  </section>;
}
