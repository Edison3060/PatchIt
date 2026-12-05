import test from 'node:test';
import assert from 'node:assert/strict';
import { resolveApiBasePath, parseHealth, requestHealth } from '../src/api/health.ts';

test('configured same-origin API base path and minimal healthy response', async () => {
  assert.equal(resolveApiBasePath('/api'), '/api');
  assert.equal(resolveApiBasePath('/'), '');
  assert.equal(parseHealth({ status: 'UP' }), 'UP');
  let called = false;
  const result = await requestHealth('/api', async (url, options) => {
    assert.equal(url, '/api/actuator/health');
    assert.equal(options.credentials, 'same-origin');
    assert.equal(options.method, 'GET');
    called = true;
    return { ok: true, json: async () => ({ status: 'UP' }) };
  });
  assert.equal(result, 'UP');
  assert.equal(called, true);
});

test('missing or hostile API config fails closed', () => {
  for (const raw of [undefined, '', 'http://attacker', '//attacker', '/api/../evil', '/api/', 'api', '/api?token=x']) {
    assert.throws(() => resolveApiBasePath(raw));
  }
});

test('non-healthy, malformed, and sensitive response rejected', () => {
  for (const payload of [null, [], '', { status: 'DOWN' }, { status: 'UNKNOWN' }, { status: 'UP', password: 'leak' }]) {
    assert.throws(() => parseHealth(payload));
  }
});

test('failed API does not synthesize healthy data', async () => {
  await assert.rejects(requestHealth('/api', async () => ({ ok: false })), /unavailable/);
  await assert.rejects(requestHealth('/api', async () => { throw new TypeError('network down'); }));
  await assert.rejects(requestHealth('/api', async () => ({ ok: true, json: async () => ({ status: 'DOWN' }) })), /unavailable/);
});
