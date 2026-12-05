import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import { createElement } from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

test('the SLA presentation renders the immutable UTC instant and an explicit user time zone', async () => {
  const fixture = JSON.parse(await readFile(new URL(
    '../../contracts/fixtures/session-13/import-sla-valid.json', import.meta.url), 'utf8'));
  const vite = await createServer({
    root: new URL('..', import.meta.url).pathname,
    optimizeDeps: { noDiscovery: true },
    server: { middlewareMode: true, hmr: false, ws: false }
  });
  try {
    const { default: SlaDeadline } = await vite.ssrLoadModule('/src/pages/SlaDeadline.tsx');
    const render = (dueAt, locale = 'en-GB') => renderToStaticMarkup(createElement(SlaDeadline, {
      dueAt, locale, timeZone: 'Asia/Bangkok'
    }));
    assert.match(render(fixture.tasks[0].dueAt),
      /UTC <time dateTime="2026-12-01T00:00:00Z">2026-12-01T00:00:00.000Z<\/time> · Local <time dateTime="2026-12-01T00:00:00Z">1 Dec 2026, 07:00:00 GMT\+7<\/time>/);
    assert.equal(render(fixture.tasks[1].dueAt), '<span>Deadline unknown</span>');
    const fallback = render(fixture.tasks[0].dueAt, 'en-US@posix');
    assert.match(fallback, /UTC <time[^>]*>2026-12-01T00:00:00\.000Z<\/time>/);
    assert.match(fallback, /Local <time[^>]*>[^<]+<\/time>/);
  } finally {
    await vite.close();
  }
});
