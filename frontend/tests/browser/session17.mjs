import assert from 'node:assert/strict';
import { pathToFileURL, fileURLToPath } from 'node:url';
import { createServer } from 'vite';

const [port, account, password, ticketId, scenario = 'board'] = process.argv.slice(2);
assert.match(port, /^\d{1,5}$/);
const sourceAddress = { board: '127.0.0.31', 'board-network': '127.0.0.32', detail: '127.0.0.33', 'detail-safety': '127.0.0.34' }[scenario];
const browserPath = process.env.PATCHIT_TEST_CHROMIUM;
const { chromium } = await import(pathToFileURL(process.env.PATCHIT_TEST_PLAYWRIGHT).href);
process.env.VITE_API_BASE_PATH = '/api';
const detailPath = `/api/tickets/${ticketId}/detail`;
let denyDetail = false;

const server = await createServer({
  configFile: false,
  root: fileURLToPath(new URL('../../', import.meta.url)),
  server: { host: '127.0.0.1', port: 0, proxy: {
    '/api': {
      target: `http://127.0.0.1:${port}`,
      localAddress: sourceAddress,
      rewrite: path => denyDetail && path === detailPath
        ? '/api/tickets/00000000-0000-4000-8000-000000000022/detail' : path
    }
  } }
});
let browser;
try {
  await server.listen();
  const address = server.httpServer.address();
  browser = await chromium.launch({ executablePath: browserPath, args: ['--no-zygote', '--single-process'] });
  const detailScenario = scenario === 'detail' || scenario === 'detail-safety';
  const page = await browser.newPage(detailScenario ? { viewport: { width: 320, height: 720 } } : {});
  page.setDefaultTimeout(8000);
  await page.goto(`http://127.0.0.1:${address.port}/login`);
  await page.locator('input[autocomplete="username"]').fill(account);
  await page.locator('input[autocomplete="current-password"]').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  if (detailScenario) {
    const detail = page.getByRole('button', { name: `View details for ticket ${ticketId}` })
      .and(page.locator('button:enabled'));
    await detail.waitFor();
    if (scenario === 'detail-safety') {
      denyDetail = true;
      await detail.focus();
      const [denied] = await Promise.all([
        page.waitForResponse(response => new URL(response.url()).pathname === detailPath),
        page.keyboard.press('Enter')
      ]);
      assert.equal(denied.status(), 404);
      await page.getByRole('alert').filter({ hasText: 'Ticket details are unavailable.' }).waitFor();
      assert.equal(denied.headers()['cache-control'], 'no-store');
      assert.equal(await page.locator('summary').filter({ hasText: /^Risk acceptance$/ }).count(), 0);
      assert.equal(await page.getByRole('region', { name: 'Ticket audit' }).count(), 0);
      await page.keyboard.press('Tab');
      const back = page.getByRole('button', { name: 'Back to tickets' });
      assert.equal(await back.evaluate(node => node === document.activeElement), true);
      denyDetail = false;
      await page.keyboard.press('Enter');
      await detail.waitFor();
    }
    await detail.focus();
    await page.keyboard.press('Enter');
    await page.getByRole('heading', { name: 'Ticket details' }).waitFor();
    await page.getByText('33333333-3333-4333-8333-333333333333', { exact: true }).waitFor();
    await page.getByText('Work log asset', { exact: false }).waitFor();
    if (scenario === 'detail-safety') {
      const timeline = page.getByRole('region', { name: 'Ticket audit' });
      await timeline.getByText('**unfinished [report](', { exact: true }).waitFor();
      await timeline.getByText('missing-report.txt (128 bytes). Download unavailable.', { exact: true }).waitFor();
      assert.equal(await timeline.getByRole('link').count(), 0);
    } else {
      await page.getByText('2026-12-01T00:00:00.000Z', { exact: true }).waitFor();
      await page.getByText('Synthetic fix summary', { exact: true }).waitFor();
      await page.getByText('Retest outcome: passed', { exact: true }).waitFor();
      const heading = page.getByRole('heading', { name: 'Ticket details' });
      assert.equal(await heading.evaluate(node => node === document.activeElement), true);
      await page.keyboard.press('Tab');
      const back = page.getByRole('button', { name: 'Back to tickets' });
      assert.equal(await back.evaluate(node => node === document.activeElement), true);
      await page.keyboard.press('Tab');
      const risk = page.locator('summary').filter({ hasText: /^Risk acceptance$/ });
      assert.equal(await risk.evaluate(node => node === document.activeElement), true);
      assert.equal(await risk.evaluate(node => getComputedStyle(node).outlineStyle), 'solid');
      await page.keyboard.press('Enter');
      await page.getByText('Risk acceptance requires an authorized review.', { exact: false }).waitFor();
      assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
      await page.keyboard.press('Space');
      await page.getByText('Risk acceptance requires an authorized review.', { exact: false }).waitFor({ state: 'hidden' });
      await page.keyboard.press('Shift+Tab');
      assert.equal(await back.evaluate(node => node === document.activeElement), true);
      await page.getByRole('button', { name: 'Back to tickets' }).click();
      await page.getByRole('region', { name: 'Resolved' }).getByText(`Ticket ${ticketId}`, { exact: true }).waitFor();
    }
  } else {
    const triage = page.getByRole('region', { name: 'Triage' });
    const inProgress = page.getByRole('region', { name: 'In progress' });
    const start = triage.getByRole('button', { name: `Start work on ticket ${ticketId}` });
    await start.waitFor();
    await page.getByRole('button', { name: 'Refresh tickets' }).focus();
    await page.keyboard.press('Tab');
    assert.equal(await start.evaluate(button => button === document.activeElement), true);
    if (scenario === 'board-network') {
      await page.route('**/api/tickets/*/start', route => {
        const params = new URLSearchParams(route.request().postData());
        params.set('expectedRevision', '1');
        return route.continue({ postData: params.toString() });
      }, { times: 1 });
      await page.keyboard.press('Enter');
      await page.getByRole('alert').filter({ hasText: 'The ticket changed.' }).waitFor();
      await start.focus();
      await page.route('**/api/tickets/*/start', route => route.abort(), { times: 1 });
      await page.keyboard.press('Enter');
      await page.getByRole('alert').filter({ hasText: 'The change could not be confirmed.' }).waitFor();
      await triage.getByText(`Ticket ${ticketId}`, { exact: true }).waitFor();
      assert.equal(await inProgress.getByText(`Ticket ${ticketId}`, { exact: true }).count(), 0);
      await page.reload();
      await start.waitFor();
    } else {
      await page.keyboard.press('Enter');
      await inProgress.getByText(`Ticket ${ticketId}`, { exact: true }).waitFor();
      await page.getByText('Work started. The board has been refreshed.').waitFor();
      await page.reload();
      await inProgress.getByText(`Ticket ${ticketId}`, { exact: true }).waitFor();
      assert.equal(await triage.getByText(`Ticket ${ticketId}`, { exact: true }).count(), 0);
    }
  }
  console.log(`Session 17 ${scenario} Chromium browser check passed`);
} finally {
  await browser?.close();
  await server.close();
}
