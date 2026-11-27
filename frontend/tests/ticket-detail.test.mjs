import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { loadTicketDetail, parseTicketDetail } from '../src/lib/tickets.ts';

async function fixture(name) {
  const path = new URL(`../../fixtures/session17/detail-${name}.json`, import.meta.url);
  return JSON.parse(await readFile(path, 'utf8'));
}

test('reads exact provenance and verification through an authenticated read request', async () => {
  const response = await fixture('valid');
  const { ticketId } = response.ticket;
  const { signal } = new AbortController();
  const detail = await loadTicketDetail('/api', ticketId, null, signal, async (path, init) => {
    assert.equal(path, `/api/tickets/${ticketId}/detail`);
    assert.equal(init.credentials, 'same-origin');
    assert.equal(init.cache, 'no-store');
    assert.equal(init.method, undefined);
    return Response.json(response);
  });
  assert.deepEqual(detail, parseTicketDetail(response, ticketId));
  assert.equal(detail.ticket.sourceFindingId, response.ticket.sourceFindingId);
  assert.equal(detail.events[0].verificationOutcome, 'PASSED');
});
