import { useCallback, useEffect, useRef, useState } from 'react';
import { resolveApiBasePath } from './api/health';
import { login, logout, registerAccount, requestSession, type AuthSession } from './api/session.ts';
import { AppShell } from './components/AppShell';
import { applyTheme, getInitialTheme, type ThemeMode } from './lib/theme';
import AssetsWorkspace from './pages/AssetsWorkspace';
import Board from './pages/Board';
import ImportsWorkspace from './pages/ImportsWorkspace';
import Login from './pages/Login';
import PostureExportPage from './pages/PostureExportPage';
import Register from './pages/Register';
import TicketWorkspace from './pages/TicketWorkspace';
import './styles.css';

type ViewState = 'checking' | 'guest' | 'authorized' | 'unavailable' | 'missing-config';

const AUTH_ROUTES = new Set(['/board', '/imports', '/assets', '/posture']);

function routePath(): string {
  return window.location.pathname;
}

export default function App() {
  const [route, setRoute] = useState(routePath);
  const [view, setView] = useState<ViewState>('checking');
  const [session, setSession] = useState<AuthSession | null>(null);
  const [error, setError] = useState('');
  const [theme, setTheme] = useState<ThemeMode>(() => getInitialTheme());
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
        if (routePath() === '/board' || routePath() === '/' || AUTH_ROUTES.has(routePath())) {
          navigate('/login', true);
        }
      } else {
        setSession(fresh);
        setView('authorized');
        if (routePath() === '/' || routePath() === '/login' || routePath() === '/register') {
          navigate('/board', true);
        }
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

  useEffect(() => {
    setTheme(getInitialTheme());
  }, [view]);

  async function signIn(username: string, password: string) {
    if (base === null) throw new Error('API unavailable');
    const fresh = await login(base, username, password);
    generation.current++;
    setSession(fresh);
    setView('authorized');
    navigate('/board', true);
  }

  async function signUp(payload: {
    email: string;
    password: string;
    displayName?: string;
    organizationName?: string;
  }) {
    if (base === null) throw new Error('API unavailable');
    const fresh = await registerAccount(base, payload);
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

  if (view === 'authorized' && session && route === '/board' && base !== null) {
    const isEmailAccount = typeof session.email === 'string' && session.email.includes('@');
    return (
      <AppShell route={route} session={session} onNavigate={navigate} onSignOut={signOut} signOutError={error}>
        {isEmailAccount ? (
          <TicketWorkspace base={base} onNavigateImports={() => navigate('/imports')} />
        ) : (
          <Board base={base} session={session} onSessionInvalid={check} onSignOut={signOut} error={error} />
        )}
      </AppShell>
    );
  }

  if (view === 'authorized' && session && base !== null && AUTH_ROUTES.has(route)) {
    return (
      <AppShell route={route} session={session} onNavigate={navigate} onSignOut={signOut} signOutError={error}>
        {route === '/imports' && (
          <ImportsWorkspace base={base} session={session} onNavigateBoard={() => navigate('/board')} />
        )}
        {route === '/assets' && <AssetsWorkspace base={base} />}
        {route === '/posture' && <PostureExportPage base={base} />}
      </AppShell>
    );
  }

  const isKnownRoute = route === '/' || route === '/login' || route === '/register' || AUTH_ROUTES.has(route);
  const isGuestLogin = isKnownRoute && view === 'guest' && route !== '/register';
  const isGuestRegister = isKnownRoute && view === 'guest' && route === '/register';

  function handleToggleTheme() {
    const next: ThemeMode = theme === 'dark' ? 'light' : 'dark';
    setTheme(next);
    applyTheme(next);
  }

  return (
    <main className="min-h-screen flex flex-col items-center justify-center p-4 bg-bg-app text-text-default relative">
      <button
        type="button"
        onClick={handleToggleTheme}
        aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
        title={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
        className="fixed top-4 right-4 w-10 h-10 rounded-full bg-bg-card border border-border-default flex items-center justify-center text-text-muted hover:text-text-strong hover:bg-bg-inset shadow-sm transition-colors"
      >
        {theme === 'dark' ? (
          <svg className="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <circle cx="12" cy="12" r="4" />
            <path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41" />
          </svg>
        ) : (
          <svg className="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
          </svg>
        )}
      </button>
      <div className="w-full max-w-md">
        <header className="mb-6 text-center">
          <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-primary text-white shadow-lg mb-4">
            <svg className="w-7 h-7" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6l7-3z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
          </div>
          {isGuestLogin ? (
            <>
              <h1 className="text-2xl font-bold text-text-strong tracking-tight">Sign in to Resolve</h1>
              <p className="text-sm text-text-muted mt-1">Sign in to your remediation workspace.</p>
            </>
          ) : isGuestRegister ? (
            <>
              <h1 id="register-title" className="text-2xl font-bold text-text-strong tracking-tight">
                Create your Resolve account
              </h1>
              <p className="text-sm text-text-muted mt-1">
                Automatically provisions your tenant and default remediation team.
              </p>
            </>
          ) : (
            <p className="text-2xl font-bold text-text-strong tracking-tight">Resolve</p>
          )}
        </header>
        {!isKnownRoute ? (
          <section className="panel text-center">
            <h1 className="text-lg font-semibold text-text-strong mb-2">Page not found</h1>
            <p className="text-sm text-text-muted mb-4">This page does not exist.</p>
            <a
              href="/login"
              onClick={e => { e.preventDefault(); navigate('/login'); }}
              className="inline-flex px-4 py-2 rounded-lg text-sm font-medium bg-primary text-white hover:bg-primary-hover"
            >
              Sign in
            </a>
          </section>
        ) : (
          <>
            {view === 'checking' && (
              <section className="panel text-center" role="status" aria-live="polite">
                <h1 className="text-base font-semibold text-text-strong mb-1">Checking session</h1>
                <p className="text-sm text-text-muted">Validating your authenticated membership…</p>
              </section>
            )}
            {view === 'missing-config' && (
              <section className="panel text-center" role="alert">
                <h1 className="text-base font-semibold text-danger mb-1">Configuration unavailable</h1>
                <p className="text-sm text-text-muted">A same-origin API path is required.</p>
              </section>
            )}
            {view === 'unavailable' && (
              <section className="panel text-center" role="alert">
                <h1 className="text-base font-semibold text-danger mb-1">Session unavailable</h1>
                <p className="text-sm text-text-muted mb-4">No tenant data has been loaded.</p>
                <button
                  type="button"
                  onClick={() => { void check(); }}
                  className="px-4 py-2 rounded-lg text-sm font-medium bg-primary text-white hover:bg-primary-hover"
                >
                  Retry session
                </button>
              </section>
            )}
            {view === 'guest' && route === '/register' && (
              <Register onRegister={signUp} onNavigateLogin={() => navigate('/login')} />
            )}
            {view === 'guest' && route !== '/register' && (
              <Login onSignIn={signIn} onNavigateRegister={() => navigate('/register')} />
            )}
            {view === 'authorized' && session && route === '/login' && (
              <section className="panel text-center">
                <h1 className="text-base font-semibold text-text-strong mb-3">Already signed in</h1>
                <button
                  type="button"
                  onClick={() => navigate('/board')}
                  className="px-4 py-2 rounded-lg text-sm font-medium bg-primary text-white hover:bg-primary-hover"
                >
                  Go to board
                </button>
              </section>
            )}
          </>
        )}
      </div>
    </main>
  );
}
