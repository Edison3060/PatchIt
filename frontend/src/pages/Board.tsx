import { useRef, useState } from 'react';
import Assets from './Assets';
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
  const [showAssets, setShowAssets] = useState(false);
  const assetsButton = useRef<HTMLButtonElement>(null);

  return <section className="status" aria-labelledby="board-title">
    <h1 id="board-title">Remediation board</h1>
    <dl className="identity"><dt>Tenant ID</dt><dd>{session.tenantId}</dd><dt>Session role</dt><dd>{session.role.replaceAll('_', ' ')}</dd></dl>
    {error && <p role="alert">{error}</p>}
    {showAssets ? <Assets base={base} onSessionInvalid={onSessionInvalid}
      onBack={() => { setShowAssets(false); requestAnimationFrame(() => assetsButton.current?.focus()); }} />
      : <>
        {session.role === 'ADMINISTRATOR' && <button ref={assetsButton} type="button" onClick={() => setShowAssets(true)}>Asset inventory</button>}
        <TicketBoard base={base} onSessionInvalid={onSessionInvalid} canSearch={session.role === 'ADMINISTRATOR'} />
      </>}
    <button type="button" onClick={() => { void onSignOut(); }}>Sign out</button>
  </section>;
}
