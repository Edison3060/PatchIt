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

test('rejects malformed evidence, mismatched ticket IDs and invalid cursor before fetch', async () => {
  const response = await fixture('invalid');
  assert.throws(() => parseTicketDetail(response, response.ticket.ticketId), /Invalid audit event/);
  const valid = await fixture('valid');
  assert.throws(() => parseTicketDetail(valid, response.ticket.sourceFindingId), /Invalid ticket details/);
  const { signal } = new AbortController();
  await assert.rejects(loadTicketDetail('/api', response.ticket.ticketId, 'invalid', signal,
    async () => assert.fail('unexpected request')), /Invalid ticket reference/);
});
