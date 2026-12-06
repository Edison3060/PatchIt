import test from 'node:test';
import assert from 'node:assert/strict';
import { login, parseSession, registerAccount } from '../src/api/session.ts';

const baseSession = {
  contractVersion: 'patchit-session/0',
  principalId: '11111111-1111-4111-8111-111111111111',
  tenantId: '22222222-2222-4222-8222-222222222222',
  role: 'ADMINISTRATOR',
  expiresAt: '2027-12-31T23:59:59Z',
  email: 'ops@example.com',
  displayName: 'Ops Lead',
  tenantKey: 'acme-ops-12345678',
  defaultTeamId: '33333333-3333-4333-8333-333333333333',
};

test('parseSession accepts allowlisted optional profile metadata', () => {
  const parsed = parseSession(baseSession, Date.parse('2026-12-06T00:00:00Z'));
  assert.equal(parsed.email, 'ops@example.com');
  assert.equal(parsed.tenantKey, 'acme-ops-12345678');
});

test('login accepts plain email addresses and registerAccount sends CSRF JSON', async () => {
  const csrf = { headerName: 'X-CSRF-TOKEN', token: 'synthetic_CSRF_TOKEN_0123456789' };
  const loggedIn = await login('/api', 'ops@example.com', 'SuperSecurePassword123', async (url) => {
    if (url.endsWith('/csrf')) return { ok: true, status: 200, json: async () => csrf };
    if (url.endsWith('/login')) return { ok: true, status: 204 };
    if (url.endsWith('/me')) return { ok: true, status: 200, json: async () => baseSession };
    return { ok: false, status: 404 };
  });
  assert.equal(loggedIn.email, 'ops@example.com');

  const registered = await registerAccount(
    '/api',
    { email: 'ops@example.com', password: 'SuperSecurePassword123', organizationName: 'Acme Ops' },
    async (url, init) => {
      if (url.endsWith('/csrf')) return { ok: true, status: 200, json: async () => csrf };
      if (url.endsWith('/register')) {
        assert.equal(init.headers['X-CSRF-TOKEN'], csrf.token);
        return { ok: true, status: 201, json: async () => baseSession };
      }
      if (url.endsWith('/me')) return { ok: true, status: 200, json: async () => baseSession };
      return { ok: false, status: 404 };
    },
  );
  assert.equal(registered.role, 'ADMINISTRATOR');
});
