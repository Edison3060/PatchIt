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
