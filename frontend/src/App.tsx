import { useCallback, useEffect, useState } from 'react';
import { requestHealth, resolveApiBasePath } from './api/health';
import './styles.css';

type ViewState = 'checking' | 'available' | 'unavailable' | 'missing-config';

export default function App() {
  const [view, setView] = useState<ViewState>('checking');
  const check = useCallback(async () => {
    setView('checking');
    let base: string;
    try {
      base = resolveApiBasePath(import.meta.env.VITE_API_BASE_PATH);
    } catch {
      setView('missing-config');
      return;
    }
    try {
      await requestHealth(base || '/');
      setView('available');
    } catch {
      setView('unavailable');
    }
  }, []);
  useEffect(() => { void check(); }, [check]);
  return <main className="shell">
    <header><div className="brand">PatchIt</div><p>Asset remediation workspace</p></header>
    <section className="status" role="status" aria-live="polite">
      <h1>Service status</h1>
      {view === 'checking' && <p>Checking backend availability…</p>}
      {view === 'available' && <p>Service online. Ticket and asset views will appear after authenticated APIs are implemented.</p>}
      {view === 'unavailable' && <p>Service unavailable. No remediation data has been loaded.</p>}
      {view === 'missing-config' && <p>API base path is not configured. Set VITE_API_BASE_PATH to a same-origin path.</p>}
      <button type="button" onClick={() => { void check(); }}>Retry connection</button>
    </section>
  </main>;
}
