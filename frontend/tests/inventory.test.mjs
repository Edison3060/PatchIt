import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { defaultFilters, loadAssets, loadTicketSearch, parseAssetDetail, parseInventory, parseTicketSearch } from '../src/lib/inventory.ts';

const assetId = '00000000-0000-4000-8000-000000000001';

async function fixture(name) {
  return JSON.parse(await readFile(new URL(`../../fixtures/session18/${name}.json`, import.meta.url), 'utf8'));
}

test('asset preview validates exact stable identity and keeps source recurrence', async () => {
  const source = await fixture('asset-valid');
  const detail = parseAssetDetail(source, assetId);
  assert.equal(detail.asset.assetId, assetId);
  assert.equal(detail.asset.ownerTeamId, null);
  assert.deepEqual(detail.findings, source.findings);
  assert.equal(detail.externalKey, null);
});

test('asset search sends literal filters and honors the backend count', async () => {
  const { asset } = await fixture('asset-valid');
  const filters = { ...defaultFilters, q: 'proxy&edge', state: 'TRIAGE', team: asset.ownerPrincipalId };
  const signal = new AbortController().signal;
  const result = await loadAssets('/api', filters, null, signal, async (url, options) => {
    assert.equal(new URL(url, 'https://resolve.test').searchParams.get('q'), 'proxy&edge');
    assert.equal(new URL(url, 'https://resolve.test').searchParams.get('team'), filters.team);
    assert.equal(new URL(url, 'https://resolve.test').searchParams.get('state'), 'TRIAGE');
    assert.equal(options.credentials, 'same-origin');
    assert.equal(options.cache, 'no-store');
    assert.equal(options.signal, signal);
    return Response.json({ contractVersion: 'resolve-asset-inventory/0', assets: [asset], total: 1, nextCursor: null });
  });
  assert.deepEqual(result, { assets: [asset], total: 1, nextCursor: null });
  assert.deepEqual(parseInventory({ contractVersion: 'resolve-asset-inventory/0', assets: [], total: 0, nextCursor: null }),
    { assets: [], total: 0, nextCursor: null });
});

test('asset preview rejects an invalid owner and a mismatched local ID', async () => {
  const source = await fixture('asset-valid');
  const invalid = await fixture('asset-invalid');
  assert.throws(() => parseAssetDetail(invalid, assetId), /Invalid asset/);
  assert.throws(() => parseAssetDetail(source, '00000000-0000-4000-8000-000000000005'), /Invalid asset details/);
});

test('validates the ticket search page and preserves server capabilities', async () => {
  const valid = await fixture('tickets-valid');
  const filters = { ...defaultFilters, q: 'proxy', state: 'TRIAGE', order: 'DESC' };
  const response = await loadTicketSearch('/api', filters, null, new AbortController().signal, async url => {
    assert.equal(url, '/api/tickets/board/search?order=DESC&q=proxy&state=TRIAGE');
    return Response.json(valid);
  });
  assert.deepEqual(response, { tickets: valid.tickets, total: 1, nextCursor: null });
  assert.throws(() => parseTicketSearch({ ...valid, nextCursor: assetId + '.' + '0'.repeat(64) }),
    /Invalid ticket search cursor/);
});

test('rejects impossible totals and treats a stale cursor as a recoverable HTTP conflict', async () => {
  const invalid = await fixture('tickets-invalid');
  assert.throws(() => parseTicketSearch(invalid), /Invalid ticket search page/);
  const signal = new AbortController().signal;
  const cursor = assetId + '.' + 'a'.repeat(64);
  await assert.rejects(loadTicketSearch('/api', defaultFilters, cursor, signal, async url => {
    assert.equal(new URL(url, 'https://resolve.test').searchParams.get('cursor'), cursor);
    return new Response(null, { status: 409 });
  }), { status: 409 });
});
