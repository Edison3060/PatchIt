import { useCallback, useEffect, useRef, useState } from 'react';
import { resolveApiBasePath } from './api/health';
import { login, logout, requestSession, type AuthSession } from './api/session.ts';
import Board from './pages/Board';
import Login from './pages/Login';
import './styles.css';

type ViewState = 'checking' | 'guest' | 'authorized' | 'unavailable' | 'missing-config';

function routePath(): string {
  return window.location.pathname;
}

export default function App() {
  const [route, setRoute] = useState(routePath);
  const [view, setView] = useState<ViewState>('checking');
  const [session, setSession] = useState<AuthSession | null>(null);
  const [error, setError] = useState('');
  const generation = useRef(0);
  const base = (() => {
    try { return resolveApiBasePath(import.meta.env.VITE_API_BASE_PATH) || '/'; }
    catch { return null; }
  })();

  const navigate = useCallback((to: string, replace = false) => {
    if (routePath() !== to) {
      if (replace) window.history.replaceState(null, '', to);
      else window.history.pushState(null, '', to);
    }
    setRoute(to);
  }, []);

  const check = useCallback(async () => {
    const version = ++generation.current;
    setSession(null);
    setView('checking');
    setError('');
    if (base === null) { setView('missing-config'); return; }
    try {
      const fresh = await requestSession(base);
      if (generation.current !== version) return;
      if (!fresh) {
        setView('guest');
        if (routePath() === '/board') navigate('/login', true);
      } else {
        setSession(fresh);
        setView('authorized');
      }
    } catch {
      if (generation.current !== version) return;
      setView('unavailable');
    }
  }, [base, navigate]);

  useEffect(() => {
    void check();
    const onPopState = () => { setRoute(routePath()); void check(); };
    window.addEventListener('popstate', onPopState);
    return () => { generation.current++; window.removeEventListener('popstate', onPopState); };
  }, [check]);

  useEffect(() => {
    if (!session) return;
    const delay = Math.max(0, Date.parse(session.expiresAt) - Date.now());
    const timer = window.setTimeout(() => {
      generation.current++;
      setSession(null);
      setView('guest');
      navigate('/login', true);
    }, Math.min(delay, 2147483647));
    return () => window.clearTimeout(timer);
  }, [session, navigate]);

  async function signIn(username: string, password: string) {
    if (base === null) throw new Error('API unavailable');
    const fresh = await login(base, username, password);
    generation.current++;
    setSession(fresh);
    setView('authorized');
    navigate('/board', true);
  }

  async function signOut() {
    if (base === null) return;
    setError('');
    try {
      await logout(base);
      generation.current++;
      setSession(null);
      setView('guest');
      navigate('/login', true);
    } catch {
      setError('Unable to confirm sign-out. Please retry.');
    }
  }

  return <main className="shell">
    <header><div className="brand">PatchIt</div><p>Asset remediation workspace</p></header>
    {route !== '/login' && route !== '/board'
      ? <section className="status"><h1>Page not found</h1><p>This page does not exist.</p><a href="/login">Sign in</a></section>
      : <>
        {view === 'checking' && <section className="status" role="status" aria-live="polite"><h1>Checking session</h1><p>Validating your authenticated membership…</p></section>}
        {view === 'missing-config' && <section className="status" role="alert"><h1>Configuration unavailable</h1><p>A same-origin API path is required.</p></section>}
        {view === 'unavailable' && <section className="status" role="alert"><h1>Session unavailable</h1><p>No tenant data has been loaded.</p><button type="button" onClick={() => { void check(); }}>Retry session</button></section>}
        {view === 'guest' && <Login onSignIn={signIn} />}
        {view === 'authorized' && session && route === '/board' && base !== null && <Board base={base} session={session} onSessionInvalid={check} onSignOut={signOut} error={error} />}
        {view === 'authorized' && session && route === '/login' && <section className="status"><h1>Already signed in</h1><button type="button" onClick={() => navigate('/board')}>Go to board</button></section>}
      </>}
  </main>;
}
