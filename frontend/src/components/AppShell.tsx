import { useLayoutEffect, useRef, useState, type ReactNode } from 'react';
import type { AuthSession } from '../api/session.ts';
import { applyTheme, getInitialTheme, type ThemeMode } from '../lib/theme.ts';
import { ThemeIcon } from './ThemeIcon.tsx';

type Props = {
  route: string;
  session: AuthSession;
  onNavigate: (to: string) => void;
  onSignOut: () => void;
  signOutError?: string;
  children: ReactNode;
};

const NAV_ITEMS = [
  { path: '/board', label: 'Board' },
  { path: '/imports', label: 'Imports' },
  { path: '/assets', label: 'Assets' },
  { path: '/posture', label: 'Posture Export' },
];

export function AppShell({ route, session, onNavigate, onSignOut, signOutError, children }: Props) {
  const [theme, setTheme] = useState<ThemeMode>(getInitialTheme);
  const linkRefs = useRef<Record<string, HTMLAnchorElement | null>>({});
  const [indicator, setIndicator] = useState<{ top: number; height: number } | null>(null);

  const activeNavPath =
    NAV_ITEMS.find(item => route === item.path || (item.path === '/board' && route.startsWith('/tickets')))?.path ??
    null;

  useLayoutEffect(() => {
    if (typeof window === 'undefined') return;
    function updateIndicator() {
      const activeEl = activeNavPath ? linkRefs.current[activeNavPath] : null;
      if (activeEl && activeEl.offsetHeight > 0) {
        setIndicator({ top: activeEl.offsetTop, height: activeEl.offsetHeight });
      } else {
        setIndicator(null);
      }
    }
    updateIndicator();
    window.addEventListener('resize', updateIndicator);
    return () => window.removeEventListener('resize', updateIndicator);
  }, [activeNavPath]);

  function toggleTheme() {
    const next: ThemeMode = theme === 'dark' ? 'light' : 'dark';
    setTheme(next);
    applyTheme(next);
  }

  const displayName = session.displayName || session.email || session.role;
  const initial = displayName.trim().charAt(0).toUpperCase() || 'R';
  const activeTitle =
    NAV_ITEMS.find(item => route === item.path || route.startsWith(item.path + '/'))?.label ??
    (route.startsWith('/tickets') ? 'Ticket Detail' : 'Resolve');

  return (
    <div className="min-h-screen flex flex-col md:flex-row bg-bg-app text-text-default">
      <aside className="w-full md:w-64 md:min-h-screen bg-sidebar-bg text-white flex flex-col shrink-0 border-b md:border-b-0 md:border-r border-white/10">
        <div className="h-16 px-4 flex items-center justify-between gap-3 border-b border-white/10">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-9 h-9 rounded-lg bg-primary text-white flex items-center justify-center shrink-0 shadow-sm">
              <svg className="w-5 h-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6l7-3z" />
                <path d="M9 12l2 2 4-4" />
              </svg>
            </div>
            <div className="min-w-0">
              <div className="font-semibold text-base leading-none tracking-tight text-white truncate">Resolve</div>
              <div className="text-[10px] text-white/55 uppercase tracking-wider mt-1 truncate">Remediation Workspace</div>
            </div>
          </div>
          <button
            type="button"
            onClick={toggleTheme}
            aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
            title={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
            className="w-8 h-8 rounded-lg border border-white/15 bg-white/5 hover:bg-white/15 text-white/80 hover:text-white flex items-center justify-center shrink-0 transition-colors"
          >
            <ThemeIcon theme={theme} />
          </button>
        </div>

        <nav aria-label="Primary navigation" className="relative px-3 py-3 flex md:flex-col gap-1 overflow-x-auto flex-1">
          {indicator && (
            <span
              aria-hidden="true"
              className="hidden md:block pointer-events-none absolute left-3 right-3 top-0 rounded-lg bg-primary shadow-sm"
              style={{
                transform: `translateY(${indicator.top}px)`,
                height: `${indicator.height}px`,
                transition: 'transform 200ms cubic-bezier(0.2, 0, 0, 1), height 200ms cubic-bezier(0.2, 0, 0, 1)',
              }}
            />
          )}
          {NAV_ITEMS.map(item => {
            const active = item.path === activeNavPath;
            return (
              <a
                key={item.path}
                ref={el => {
                  linkRefs.current[item.path] = el;
                }}
                href={item.path}
                onClick={event => {
                  event.preventDefault();
                  onNavigate(item.path);
                }}
                aria-current={active ? 'page' : undefined}
                className={`relative z-10 flex items-center gap-2.5 px-3 py-2 rounded-lg text-sm font-medium transition-colors whitespace-nowrap ${
                  active
                    ? indicator
                      ? 'bg-primary md:bg-transparent text-white shadow-sm md:shadow-none'
                      : 'bg-primary text-white shadow-sm'
                    : 'text-white/75 hover:bg-white/10 hover:text-white'
                }`}
              >
                {item.label}
              </a>
            );
          })}
        </nav>

        <div className="hidden md:block px-3 py-3 border-t border-white/10">
          <p className="px-3 text-[10px] uppercase tracking-wider text-white/45 mb-1.5">RES Suite</p>
          <div className="grid grid-cols-2 gap-1.5">
            <a
              href="https://research.weilong.dev"
              rel="noopener noreferrer"
              className="px-2.5 py-1.5 rounded-md text-xs text-white/70 hover:text-white hover:bg-white/10 border border-white/10 transition-colors truncate"
            >
              Research
            </a>
            <a
              href="https://rescore.weilong.dev"
              rel="noopener noreferrer"
              className="px-2.5 py-1.5 rounded-md text-xs text-white/70 hover:text-white hover:bg-white/10 border border-white/10 transition-colors truncate"
            >
              Rescore
            </a>
            <span
              aria-current="location"
              className="px-2.5 py-1.5 rounded-md text-xs font-semibold bg-primary/20 text-white border border-primary/40 truncate"
            >
              Resolve
            </span>
            <a
              href="https://result.weilong.dev"
              rel="noopener noreferrer"
              className="px-2.5 py-1.5 rounded-md text-xs text-white/70 hover:text-white hover:bg-white/10 border border-white/10 transition-colors truncate"
            >
              Result
            </a>
          </div>
        </div>

        <div className="px-3 py-3 border-t border-white/10 flex flex-wrap md:flex-col items-center md:items-stretch justify-between gap-2 min-w-0">
          <div className="flex items-center gap-2.5 px-2 py-1 min-w-0 max-w-full">
            <div
              aria-hidden="true"
              className="w-7 h-7 rounded-full bg-primary flex items-center justify-center text-xs font-semibold text-white shrink-0"
            >
              {initial}
            </div>
            <div className="min-w-0">
              <div className="text-sm text-white/90 truncate" title={displayName}>
                {displayName}
              </div>
              <div className="text-[11px] text-white/50 truncate">{session.role}</div>
            </div>
          </div>
          <button
            type="button"
            onClick={onSignOut}
            className="flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium text-white/80 hover:bg-danger hover:text-white border border-white/15 md:border-transparent transition-colors text-left"
          >
            <svg className="w-4 h-4 shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
              <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
              <polyline points="16 17 21 12 16 7" />
              <line x1="21" y1="12" x2="9" y2="12" />
            </svg>
            Sign out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 bg-bg-canvas border-b border-border-subtle h-16 px-4 md:px-6 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <span className="text-lg font-semibold text-text-strong truncate">{activeTitle}</span>
            {session.tenantKey && (
              <span className="hidden sm:inline-flex items-center px-2 py-0.5 rounded-md text-xs font-mono bg-bg-inset text-text-muted">
                {session.tenantKey}
              </span>
            )}
          </div>
          <div className="text-xs text-text-muted font-mono truncate" title={`Tenant UUID: ${session.tenantId}`}>
            Tenant: {session.tenantId.slice(0, 8)}…
          </div>
        </header>

        <main id="main" className="flex-1 p-4 md:p-6 lg:p-8 min-w-0">
          <div className="max-w-6xl mx-auto min-w-0">
            {signOutError && (
              <p role="alert" className="notice-error text-sm mb-4">
                {signOutError}
              </p>
            )}
            {children}
          </div>
        </main>
      </div>
    </div>
  );
}
