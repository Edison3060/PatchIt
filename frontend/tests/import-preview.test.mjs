import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { createElement } from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';
import { parseImportPreview } from '../src/api/import-preview.ts';

async function fixture(file) {
  return JSON.parse(await readFile(new URL(`../../contracts/fixtures/session-08/${file}.json`, import.meta.url)));
}

async function withImportView(run) {
  const vite = await createServer({
    root: fileURLToPath(new URL('..', import.meta.url)),
    configFile: false,
    appType: 'custom',
    optimizeDeps: { noDiscovery: true },
    server: { middlewareMode: true, hmr: false }
  });
  try {
    const { default: Imports } = await vite.ssrLoadModule('/src/pages/Imports.tsx');
    await run(response => renderToStaticMarkup(createElement(Imports, { response })));
  } finally {
    await vite.close();
  }
}

test('validated preview preserves provenance and exact candidate count', async () => {
  const source = await fixture('valid-import-preview');
  assert.deepEqual(parseImportPreview(source), source);
  const matched = source.findings[0];
  const duplicate = { ...source, accepted: 2, findings: [...source.findings, matched] };
  assert.equal(parseImportPreview(duplicate).ticketCandidateCount, 1);
  const secondAsset = { ...matched, assetId: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb' };
  const separate = { ...duplicate, ticketCandidateCount: 2, findings: [...source.findings, secondAsset] };
  assert.equal(parseImportPreview(separate).ticketCandidateCount, 2);
});

test('React renders candidate counts and review provenance', async () => {
  const source = await fixture('valid-import-preview');
  await withImportView(render => {
    const html = render(source);
    assert.match(html, /<dt>Matched<\/dt><dd>1<\/dd>/);
    assert.match(html, /<dt>Needs asset review<\/dt><dd>1<\/dd>/);
    assert.match(html, /<dt>Conflicts<\/dt><dd>0<\/dd>/);
    assert.match(html, /<dt>Distinct ticket candidates<\/dt><dd>1<\/dd>/);
    assert.match(html, /33333333-3333-4333-8333-333333333333/);
    assert.match(html, /55555555-5555-4555-8555-555555555555/);
    assert.match(html, /44444444-4444-4444-8444-444444444444/);
    assert.match(html, /<td>Unresolved<\/td>/);
    assert.doesNotMatch(html, /role="alert"|CMDB:/);
  });
});

test('malformed responses fail closed without leaking source data', async () => {
  const ready = await fixture('valid-import-preview');
  const invalid = await fixture('invalid-import-preview');
  const cases = [
    invalid,
    { ...ready, contractVersion: 'wrong/9' },
    { ...ready, accepted: 2 },
    { ...ready, ticketCandidateCount: 2 },
    { ...ready, rawPayload: 'private-evidence' },
    { ...ready, findings: [{ ...ready.findings[0], assetId: null }, ready.findings[1]] },
    { ...ready, findings: [ready.findings[0], { ...ready.findings[1], assetId: ready.findings[0].assetId }] },
    { ...ready, conflicts: 1, findings: [ready.findings[0], ready.findings[1], ,] }
  ];
  for (const response of cases) {
    assert.throws(() => parseImportPreview(response), /^Error: Invalid import preview$/);
  }
});

test('React rejection displays fixed actionable guidance and no review counts', async () => {
  const invalid = await fixture('invalid-import-preview');
  const { accepted: ignored, ...rejected } = invalid;
  await withImportView(render => {
    const html = render(rejected);
    assert.match(html, /role="alert"/);
    assert.match(html, /File rejected/);
    assert.match(html, /request a fresh JudgeIt file/);
    assert.doesNotMatch(html, /Distinct ticket candidates|<table>|INVALID_FILE/);

    const unauthorized = render({ ...rejected, code: 'SOURCE_NOT_AUTHORIZED' });
    assert.match(unauthorized, /authorized for this PatchIt workspace/);
    assert.doesNotMatch(unauthorized, /SOURCE_NOT_AUTHORIZED|<table>/);

    const malformed = render({ ...invalid, rawPayload: '<script>private-evidence</script>' });
    assert.match(malformed, /Import preview unavailable/);
    assert.doesNotMatch(malformed, /private-evidence|<script>|<table>/);
  });
});
