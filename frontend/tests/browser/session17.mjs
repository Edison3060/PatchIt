import assert from 'node:assert/strict';
import { pathToFileURL, fileURLToPath } from 'node:url';
import { createServer } from 'vite';

const [port, account, password, ticketId, scenario = 'board'] = process.argv.slice(2);
assert.match(port, /^\d{1,5}$/);
const sourceAddress = scenario === 'board-network' ? '127.0.0.32' : '127.0.0.31';
const browserPath = process.env.PATCHIT_TEST_CHROMIUM;
const { chromium } = await import(pathToFileURL(process.env.PATCHIT_TEST_PLAYWRIGHT).href);
process.env.VITE_API_BASE_PATH = '/api';

const server = await createServer({
  configFile: false,
  root: fileURLToPath(new URL('../../', import.meta.url)),
  server: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: `http://127.0.0.1:${port}`, localAddress: sourceAddress } } }
});
let browser;
try {
  await server.listen();
  const address = server.httpServer.address();
  browser = await chromium.launch({ executablePath: browserPath, args: ['--no-zygote', '--single-process'] });
  const page = await browser.newPage();
  page.setDefaultTimeout(8000);
  await page.goto(`http://127.0.0.1:${address.port}/login`);
  await page.locator('input[autocomplete="username"]').fill(account);
  await page.locator('input[autocomplete="current-password"]').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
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
  console.log(`Session 17 ${scenario} Chromium browser check passed`);
} finally {
  await browser?.close();
  await server.close();
}
