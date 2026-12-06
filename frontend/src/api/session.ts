import { resolveApiBasePath } from './health.ts';

export type SessionRole = 'TEAM_MEMBER' | 'ASSET_OWNER' | 'VERIFIER' | 'RISK_APPROVER' | 'ADMINISTRATOR';

export type AuthSession = {
  contractVersion: 'resolve-session/0';
  principalId: string;
  tenantId: string;
  role: SessionRole;
  expiresAt: string;
  email?: string;
  displayName?: string;
  tenantKey?: string;
  defaultTeamId?: string;
};

type CsrfToken = { headerName: 'X-CSRF-TOKEN'; token: string };

const roles: readonly string[] = ['TEAM_MEMBER', 'ASSET_OWNER', 'VERIFIER', 'RISK_APPROVER', 'ADMINISTRATOR'];
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const allowedSessionKeys = new Set([
  'contractVersion', 'expiresAt', 'principalId', 'role', 'tenantId',
  'email', 'displayName', 'tenantKey', 'defaultTeamId'
]);
const emailPattern = /^[a-zA-Z0-9][a-zA-Z0-9._+-]{0,63}@[a-zA-Z0-9][a-zA-Z0-9.-]{0,180}\.[a-zA-Z]{2,24}$/;
const scopedLoginPattern = /^[A-Za-z0-9._-]{1,120}\/[A-Za-z0-9._-]{1,64}$/;

export function parseSession(value: unknown, now = Date.now()): AuthSession {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Invalid session');
  const data = value as Record<string, unknown>;
  for (const key of Object.keys(data)) {
    if (!allowedSessionKeys.has(key)) throw new Error('Invalid session');
  }
  if (data.contractVersion !== 'resolve-session/0' || typeof data.principalId !== 'string'
    || !uuid.test(data.principalId) || typeof data.tenantId !== 'string'
    || !uuid.test(data.tenantId) || typeof data.role !== 'string'
    || !roles.includes(data.role) || typeof data.expiresAt !== 'string'
    || !/^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(?:\.\d+)?Z$/.test(data.expiresAt)
    || !Number.isFinite(Date.parse(data.expiresAt)) || Date.parse(data.expiresAt) <= now) {
    throw new Error('Invalid session');
  }
  if (data.email !== undefined && typeof data.email !== 'string') throw new Error('Invalid session');
  if (data.displayName !== undefined && typeof data.displayName !== 'string') throw new Error('Invalid session');
  if (data.tenantKey !== undefined && typeof data.tenantKey !== 'string') throw new Error('Invalid session');
  if (data.defaultTeamId !== undefined && (typeof data.defaultTeamId !== 'string' || !uuid.test(data.defaultTeamId))) {
    throw new Error('Invalid session');
  }
  return data as AuthSession;
}

export function parseCsrf(value: unknown): CsrfToken {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Invalid CSRF response');
  const data = value as Record<string, unknown>;
  if (Object.keys(data).sort().join(',') !== 'headerName,token' || data.headerName !== 'X-CSRF-TOKEN'
    || typeof data.token !== 'string' || !/^[A-Za-z0-9+/_=-]{16,256}$/.test(data.token)) {
    throw new Error('Invalid CSRF response');
  }
  return { headerName: 'X-CSRF-TOKEN', token: data.token };
}

export async function getCsrf(base: string, fetcher: typeof fetch, signal?: AbortSignal): Promise<CsrfToken> {
  const response = await fetcher(`${resolveApiBasePath(base)}/auth/csrf`, {
    method: 'GET', headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store', signal
  });
  if (!response.ok) throw new Error('Session security unavailable');
  return parseCsrf(await response.json());
}

export async function requestSession(base: string, fetcher: typeof fetch = fetch,
  now = Date.now()): Promise<AuthSession | null> {
  const response = await fetcher(`${resolveApiBasePath(base)}/auth/me`, {
    method: 'GET', headers: { Accept: 'application/json' }, credentials: 'same-origin', cache: 'no-store'
  });
  if (response.status === 401) return null;
  if (!response.ok) throw new Error('Session unavailable');
  return parseSession(await response.json(), now);
}

export async function login(base: string, username: string, password: string,
  fetcher: typeof fetch = fetch): Promise<AuthSession> {
  const trimmed = username.trim();
  if ((!scopedLoginPattern.test(trimmed) && !emailPattern.test(trimmed))
    || password.length < 1 || password.length > 256) {
    throw new Error('Sign-in unsuccessful');
  }
  const csrf = await getCsrf(base, fetcher);
  const response = await fetcher(`${resolveApiBasePath(base)}/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded', [csrf.headerName]: csrf.token },
    body: new URLSearchParams({ username: trimmed, password }).toString(), credentials: 'same-origin', cache: 'no-store'
  });
  if (response.status !== 204) throw new Error('Sign-in unsuccessful');
  const session = await requestSession(base, fetcher);
  if (!session) throw new Error('Sign-in unsuccessful');
  return session;
}

export async function registerAccount(
  base: string,
  payload: { email: string; password: string; displayName?: string; organizationName?: string },
  fetcher: typeof fetch = fetch
): Promise<AuthSession> {
  const csrf = await getCsrf(base, fetcher);
  const response = await fetcher(`${resolveApiBasePath(base)}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json', [csrf.headerName]: csrf.token },
    body: JSON.stringify(payload),
    credentials: 'same-origin',
    cache: 'no-store'
  });
  if (!response.ok) {
    let msg = 'Registration failed.';
    try {
      const err = (await response.json()) as { error?: string };
      if (err.error) msg = err.error;
    } catch {
      // ignore json parse failure
    }
    throw new Error(msg);
  }
  const session = await requestSession(base, fetcher);
  if (!session) throw new Error('Registration succeeded, but session could not be established.');
  return session;
}

export async function logout(base: string, fetcher: typeof fetch = fetch): Promise<void> {
  const csrf = await getCsrf(base, fetcher);
  const response = await fetcher(`${resolveApiBasePath(base)}/auth/logout`, {
    method: 'POST', headers: { [csrf.headerName]: csrf.token }, credentials: 'same-origin', cache: 'no-store'
  });
  if (response.status !== 204 && response.status !== 401) throw new Error('Sign-out could not be confirmed');
}
