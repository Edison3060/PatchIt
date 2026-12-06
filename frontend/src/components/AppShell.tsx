import { useState, type ReactNode } from 'react';
import type { AuthSession } from '../api/session.ts';
import { applyTheme, getInitialTheme, type ThemeMode } from '../lib/theme.ts';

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

  function toggleTheme() {
    const next: ThemeMode = theme === 'dark' ? 'light' : 'dark';
    setTheme(next);
    applyTheme(next);
  }

  const displayName = session.displayName || session.email || session.role;
  const initial = displayName.trim().charAt(0).toUpperCase() || 'P';
  const activeTitle =
    NAV_ITEMS.find(item => route === item.path || route.startsWith(item.path + '/'))?.label ??
    (route.startsWith('/tickets') ? 'Ticket Detail' : 'Resolve');

  return (
    <div className="min-h-screen flex flex-col md:flex-row bg-bg-app text-text-default">
      <aside className="w-full md:w-64 md:min-h-screen bg-sidebar-bg text-white flex flex-col shrink-0 border-b md:border-b-0 md:border-r border-white/10">
        <div className="px-4 py-4 flex items-center justify-between gap-3 border-b border-white/10">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-lg bg-primary flex items-center justify-center font-bold text-sm text-white shrink-0">
              PI
            </div>
            <div className="min-w-0">
              <div className="font-semibold text-sm tracking-tight text-white truncate">Resolve</div>
              <div className="text-[11px] text-white/55 truncate">Remediation Workspace</div>
            </div>
          </div>
          <button
            type="button"
            onClick={toggleTheme}
            aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
            className="px-2 py-1 rounded-md text-xs font-medium text-white/75 hover:text-white hover:bg-white/10 border border-white/15 transition-colors shrink-0"
          >
            {theme === 'dark' ? 'Light' : 'Dark'}
          </button>
        </div>

        <nav aria-label="Primary navigation" className="px-3 py-3 flex md:flex-col gap-1 overflow-x-auto flex-1">
          {NAV_ITEMS.map(item => {
            const active = route === item.path || (item.path === '/board' && route.startsWith('/tickets'));
            return (
              <a
                key={item.path}
                href={item.path}
                onClick={event => {
                  event.preventDefault();
                  onNavigate(item.path);
                }}
                aria-current={active ? 'page' : undefined}
                className={`flex items-center gap-2.5 px-3 py-2 rounded-lg text-sm font-medium transition-colors whitespace-nowrap ${
                  active
                    ? 'bg-primary text-white shadow-sm'
                    : 'text-white/75 hover:bg-white/10 hover:text-white'
                }`}
              >
                {item.label}
              </a>
            );
          })}
        </nav>

        <div className="hidden md:block px-3 py-3 border-t border-white/10">
          <p className="px-3 text-[10px] uppercase tracking-wider text-white/45 mb-1.5">Security Suite</p>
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
            className="px-3 py-2 rounded-lg text-sm font-medium text-white/80 hover:bg-danger hover:text-white border border-white/15 md:border-transparent transition-colors text-left"
          >
            Sign out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 bg-bg-canvas border-b border-border-subtle px-4 md:px-6 py-3 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <span className="text-sm font-semibold text-text-strong truncate">{activeTitle}</span>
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
