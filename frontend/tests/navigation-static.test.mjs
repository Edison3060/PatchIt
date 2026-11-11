import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

async function source(path) {
  return readFile(new URL(path, import.meta.url), 'utf8');
}

test('read-only board gated by session request, including deep-link recheck', async () => {
  const app = await source('../src/App.tsx');
  assert.match(app, /await requestSession\(base\)/);
  assert.match(app, /routePath\(\) === '\/board'/);
  assert.match(app, /navigate\('\/login', true\)/);
  assert.match(app, /popstate/);
  assert.match(app, /view === 'authorized' && session && route === '\/board'/);
  assert.doesNotMatch(app, /localStorage|sessionStorage/);
});

test('semantic login, status, and responsive focus are authored', async () => {
  const login = await source('../src/pages/Login.tsx');
  const styles = await source('../src/styles.css');
  assert.match(login, /<label htmlFor="login-name">/);
  assert.match(login, /<label htmlFor="login-password">/);
  assert.match(login, /type="password" autoComplete="current-password"/);
  assert.match(login, /role="alert"/);
  assert.match(styles, /focus-visible/);
  assert.match(styles, /@media \(max-width: 480px\)/);
});

test('server proxy keeps auth paths and preserves dedicated health exception', async () => {
  const vite = await source('../vite.config.ts');
  const nginx = await source('../nginx.conf');
  assert.match(vite, /rewrite: proxyTargetPath/);
  assert.match(nginx, /location = \/api\/actuator\/health/);
  assert.match(nginx, /location \/api\/ \{/);
  assert.match(nginx, /proxy_pass http:\/\/backend:8080;/);
  assert.doesNotMatch(nginx, /proxy_pass http:\/\/backend:8080\/;/);
});
