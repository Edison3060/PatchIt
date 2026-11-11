import test from 'node:test';
import assert from 'node:assert/strict';
import { parseSession, parseCsrf, requestSession, login, logout } from '../src/api/session.ts';
import { proxyTargetPath } from '../src/api/proxy-path.ts';

const session = { contractVersion: 'patchit-session/0', principalId: '11111111-1111-4111-8111-111111111111', tenantId: '22222222-2222-4222-8222-222222222222', role: 'TEAM_MEMBER', expiresAt: '2027-12-31T23:59:59Z' };
const csrf = { headerName: 'X-CSRF-TOKEN', token: 'synthetic_CSRF_TOKEN_0123456789' };

test('session projection strictly validated, including expiry and tenant', () => {
  assert.equal(parseSession(session, Date.parse('2026-11-11T00:00:00Z')).role, 'TEAM_MEMBER');
  for (const invalid of [null, [], { ...session, role: 'SUPER_ADMIN' }, { ...session, tenantId: 'x' }, { ...session, password: 'leaked' }, { ...session, expiresAt: '2020-01-01T00:00:00Z' }]) {
    assert.throws(() => parseSession(invalid, Date.parse('2026-11-11T00:00:00Z')));
  }
  assert.throws(() => parseSession(session, Date.parse('2028-01-01T00:00:00Z')));
});

test('csrf tokens require expected header and do not accept extra fields', () => {
  assert.deepEqual(parseCsrf(csrf), csrf);
  for (const invalid of [{ headerName: 'Location', token: csrf.token }, { ...csrf, password: 'secret' }, { headerName: 'X-CSRF-TOKEN', token: 'bad' }]) assert.throws(() => parseCsrf(invalid));
});

test('anonymous request and forbidden response never invent a signed-in identity', async () => {
  let calls = 0;
  const absent = await requestSession('/api', async (url, opts) => {
    assert.equal(url, '/api/auth/me');
    assert.equal(opts.credentials, 'same-origin');
    assert.equal(opts.cache, 'no-store');
    calls++;
    return { status: 401 };
  });
  assert.equal(absent, null);
  assert.equal(calls, 1);
  await assert.rejects(requestSession('/api', async () => ({ status: 403, ok: false })), /unavailable/);
  await assert.rejects(requestSession('/api', async () => ({ status: 200, ok: true, json: async () => ({ ...session, role: 'FORGED' }) })), /Invalid/);
});

test('login exchanges CSRF on same origin and revalidates actual session', async () => {
  const calls = [];
  const signed = await login('/api', 'demo/team', 'secret-private', async (url, opts) => {
    calls.push([url, opts]);
    if (url.endsWith('/csrf')) return { ok: true, json: async () => csrf };
    if (url.endsWith('/login')) return { status: 204 };
    if (url.endsWith('/me')) return { status: 200, ok: true, json: async () => session };
    throw Error('wrong route');
  });
  assert.equal(signed.tenantId, session.tenantId);
  assert.deepEqual(calls.map(([url]) => url), ['/api/auth/csrf', '/api/auth/login', '/api/auth/me']);
  assert.equal(calls[1][1].headers['X-CSRF-TOKEN'], csrf.token);
  assert.equal(calls[1][1].credentials, 'same-origin');
  assert.match(calls[1][1].body, /username=demo%2Fteam/);
  assert.doesNotMatch(JSON.stringify(calls[1][1].headers), /secret-private/);
});

test('sign-in failure and hostile base do not expose server details', async () => {
  await assert.rejects(login('https://attacker.test', 'demo/team', 'secret', async () => ({ ok: true, json: async () => csrf })));
  await assert.rejects(login('/api', 'badname', 'secret', async () => { throw Error('must not call'); }), /unsuccessful/);
  await assert.rejects(login('/api', 'demo/team', 'secret', async url => url.endsWith('/csrf') ? { ok: true, json: async () => csrf } : { status: 401 }), /unsuccessful/);
});

test('logout obtains a fresh CSRF and submits empty same-origin POST', async () => {
  let posted = false;
  await logout('/api', async (url, opts) => {
    if (url.endsWith('/csrf')) return { ok: true, json: async () => csrf };
    assert.equal(url, '/api/auth/logout');
    assert.equal(opts.credentials, 'same-origin');
    assert.equal(opts.headers['X-CSRF-TOKEN'], csrf.token);
    assert.equal(opts.body, undefined);
    posted = true;
    return { status: 204 };
  });
  assert.equal(posted, true);
  await assert.rejects(logout('/api', async url => url.endsWith('/csrf') ? { ok: true, json: async () => csrf } : { status: 403 }), /not be confirmed/);
});

test('dev proxy preserves backend /api auth paths; health only rewrite', () => {
  assert.equal(proxyTargetPath('/api/auth/me'), '/api/auth/me');
  assert.equal(proxyTargetPath('/api/assets/123'), '/api/assets/123');
  assert.equal(proxyTargetPath('/api/actuator/health'), '/actuator/health');
  assert.equal(proxyTargetPath('/api/actuator/health?x=1'), '/actuator/health?x=1');
  assert.equal(proxyTargetPath('/api/actuator/healthy'), '/api/actuator/healthy');
});
