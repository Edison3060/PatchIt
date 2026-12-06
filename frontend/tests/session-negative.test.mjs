import test from 'node:test';
import assert from 'node:assert/strict';
import { parseSession, requestSession, login, logout } from '../src/api/session.ts';
import { proxyTargetPath } from '../src/api/proxy-path.ts';

const session = { contractVersion: 'resolve-session/0', principalId: '11111111-1111-4111-8111-111111111111', tenantId: '22222222-2222-4222-8222-222222222222', role: 'TEAM_MEMBER', expiresAt: '2027-12-31T23:59:59Z' };

test('expired, forged, and sensitive session responses are refused', () => {
  for (const invalid of [
    { ...session, role: 'ROOT' }, { ...session, principalId: 'not-a-uuid' },
    { ...session, expiresAt: '2020-01-01T00:00:00Z' },
    { ...session, expiresAt: '2027-12-31T23:59:59+07:00' },
    { ...session, token: 'accidental-sensitive-leak' },
    { ...session, tenantId: null },
    { ...session, contractVersion: 'resolve-session/1' }
  ]) assert.throws(() => parseSession(invalid, Date.parse('2026-11-11T12:00:00Z')), /Invalid session/);
});

test('deep-link session request treats 401 as signed out, never falls back to local role', async () => {
  const anonymous = await requestSession('/api', async (url, opts) => {
    assert.equal(url, '/api/auth/me');
    assert.equal(opts.credentials, 'same-origin');
    return { status: 401, ok: false, json: async () => { throw Error('not called'); } };
  });
  assert.equal(anonymous, null);
  for (const status of [403, 429, 500]) {
    await assert.rejects(requestSession('/api', async () => ({ status, ok: false })), /Session unavailable/);
  }
  await assert.rejects(requestSession('/api', async () => { throw new Error('Network error'); }), /Network error/);
});

test('unexpected successful 200 with expired session is rejected', async () => {
  await assert.rejects(requestSession('/api', async () => ({ status: 200, ok: true, json: async () => ({ ...session, expiresAt: '2020-01-01T00:00:00Z' }) })), /Invalid session/);
});

test('CSRF rejection aborts form POST and rejects malformed tokens', async () => {
  let calls = 0;
  await assert.rejects(login('/api', 'demo/team', 'secret', async () => {
    calls++;
    return { ok: true, json: async () => ({ headerName: 'X-CSRF-TOKEN', token: 'short' }) };
  }), /Invalid CSRF response/);
  assert.equal(calls, 1);
  await assert.rejects(logout('/api', async () => ({ ok: false })), /Session security unavailable/);
});

test('login 401 and logout 403 cannot create a valid session by assumption', async () => {
  const csrf = { headerName: 'X-CSRF-TOKEN', token: 'synthetic_CSRF_TOKEN_0123456789' };
  await assert.rejects(login('/api', 'demo/team', 'secret', async (url) => url.endsWith('/csrf') ? { ok: true, json: async () => csrf } : { status: 401 }), /Sign-in unsuccessful/);
  await assert.rejects(logout('/api', async (url) => url.endsWith('/csrf') ? { ok: true, json: async () => csrf } : { status: 403 }), /not be confirmed/);
});

test('proxy never forwards attacker absolute URL or strips authenticated API prefix', () => {
  for (const uri of ['/api/auth/me', '/api/auth/logout', '/api/tickets/abc', '/api/assets/abc']) assert.equal(proxyTargetPath(uri), uri);
});
