import assert from 'node:assert/strict';
import { pathToFileURL, fileURLToPath } from 'node:url';
import { createServer } from 'vite';

const [port, account, password, team, scenario] = process.argv.slice(2);
assert.match(port, /^\d{1,5}$/);
const { chromium } = await import(pathToFileURL(process.env.PATCHIT_TEST_PLAYWRIGHT).href);
process.env.VITE_API_BASE_PATH = '/api';

const server = await createServer({
  configFile: false,
  root: fileURLToPath(new URL('../../', import.meta.url)),
  server: { host: '127.0.0.1', port: 0, proxy: { '/api': {
    target: `http://127.0.0.1:${port}`, localAddress: scenario === 'filters' ? '127.0.0.45' : '127.0.0.46'
  } } }
});

async function focusAndEnter(page, control) {
  await control.focus();
  await page.keyboard.press('Enter');
}

async function noHorizontalOverflow(page) {
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
}

async function submitFilters(page, kind, teamId) {
  const search = page.getByRole('searchbox', { name: `Search ${kind}` });
  await search.fill('bulk-proxy');
  await search.focus();
  await page.keyboard.press('Tab');
  const teamField = page.getByRole('textbox', { name: 'Owner team ID' });
  assert.equal(await teamField.evaluate(node => node === document.activeElement), true);
  await teamField.fill(teamId);
  await page.getByLabel('Ticket state').selectOption('TRIAGE');
  await page.getByLabel('Sort by ID').selectOption('DESC');
  await focusAndEnter(page, page.getByRole('button', { name: 'Apply filters' }));
}

let browser;
try {
  await server.listen();
  const address = server.httpServer.address();
  browser = await chromium.launch({ executablePath: process.env.PATCHIT_TEST_CHROMIUM,
    args: ['--no-zygote', '--single-process'] });
  const page = await browser.newPage({ viewport: { width: 320, height: 720 } });
  page.setDefaultTimeout(8000);
  await page.goto(`http://127.0.0.1:${address.port}/login`);
  await page.locator('input[autocomplete="username"]').fill(account);
  await page.locator('input[autocomplete="current-password"]').fill(password);
  await focusAndEnter(page, page.getByRole('button', { name: 'Sign in' }));

  if (scenario === 'filters') {
    await focusAndEnter(page, page.getByRole('button', { name: 'Asset inventory', exact: true }));
    await page.getByRole('status').getByText('1 matching assets').waitFor();
    await submitFilters(page, 'assets', team);
    await page.getByRole('status').getByText('1 matching assets').waitFor();
    await focusAndEnter(page, page.getByRole('button', { name: 'Work log asset' }));
    await page.getByRole('heading', { name: 'Work log asset' }).waitFor();
    await page.getByText('bulk-proxy', { exact: true }).waitFor();
    await noHorizontalOverflow(page);
    await focusAndEnter(page, page.getByRole('button', { name: 'Back to asset inventory' }));
    await focusAndEnter(page, page.getByRole('button', { name: 'Back to tickets' }));
    await page.getByRole('button', { name: 'Ticket filters', exact: true }).waitFor();
    await focusAndEnter(page, page.getByRole('button', { name: 'Ticket filters', exact: true }));
    await page.getByRole('status').getByText('51 matching tickets').waitFor();
    await submitFilters(page, 'tickets', team);
    await page.getByRole('status').getByText('51 matching tickets').waitFor();
    const triage = page.getByRole('region', { name: 'Triage' });
    assert.equal(await triage.getByRole('listitem').count(), 25);
    await focusAndEnter(page, page.getByRole('button', { name: 'Next tickets' }));
    await page.getByRole('status').getByText('51 matching tickets').waitFor();
    assert.equal(await triage.getByRole('listitem').count(), 25);
    await noHorizontalOverflow(page);
  } else {
    assert.fail('Unknown browser scenario');
  }
  console.log('Chromium inventory check passed');
} finally {
  await browser?.close();
  await server.close();
}
