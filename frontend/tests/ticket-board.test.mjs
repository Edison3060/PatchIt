import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { loadBoard, parseBoard, startTicket } from '../src/lib/tickets.ts';

async function fixture(name) {
  const path = new URL(`../../fixtures/session17/board-${name}.json`, import.meta.url);
  return JSON.parse(await readFile(path, 'utf8'));
}

test('start sends the confirmed revision and refresh reads the server column', async () => {
  const before = await fixture('valid');
  const after = structuredClone(before);
  Object.assign(after.tickets[0], { state: 'IN_PROGRESS', revision: 1, canStart: false });
  const calls = [];
  const fetcher = async (url, init) => {
    calls.push([url, init]);
    if (url.endsWith('/csrf')) return Response.json({ headerName: 'X-CSRF-TOKEN', token: 'syntheticCsrfToken01' });
    if (url.endsWith('/start')) return new Response(null, { status: 204 });
    return Response.json(calls.length === 1 ? before : after);
  };
  const { signal } = new AbortController();
  const initial = await loadBoard('/api', signal, fetcher);
  const card = initial.tickets[0];
  assert.deepEqual(initial, parseBoard(before));
  const requestId = '10000000-0000-4000-8000-000000000003';
  await startTicket('/api', card, signal, fetcher, requestId);
  assert.equal(card.state, 'TRIAGE');
  assert.equal(calls[2][0], `/api/tickets/${card.ticketId}/start`);
  assert.equal(calls[2][1].headers['X-CSRF-TOKEN'], 'syntheticCsrfToken01');
  assert.equal(calls[2][1].body.get('requestId'), requestId);
  assert.equal(calls[2][1].body.get('expectedRevision'), '0');
  assert.equal(calls[2][1].credentials, 'same-origin');
  assert.equal((await loadBoard('/api', signal, fetcher)).tickets[0].state, 'IN_PROGRESS');
});

test('rejects malformed and duplicated board data and unadvertised commands', async () => {
  assert.throws(() => parseBoard({ contractVersion: 'patchit-ticket-board/0', tickets: null, truncated: false }));
  const invalid = await fixture('invalid');
  assert.throws(() => parseBoard(invalid), /Invalid board ticket/);
  const valid = await fixture('valid');
  assert.throws(() => parseBoard({ ...valid, tickets: [...valid.tickets, ...valid.tickets] }), /Invalid board ticket/);

  const ticket = { ...valid.tickets[0], canStart: false };
  const { signal } = new AbortController();
  await assert.rejects(startTicket('/api', ticket, signal, async () => assert.fail('unexpected request')),
    /Start work unavailable/);
});
