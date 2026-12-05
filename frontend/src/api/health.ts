export type HealthStatus = 'UP';

export function resolveApiBasePath(raw: string | undefined): string {
  if (!raw || !/^\/(?!\/)[a-zA-Z0-9/_-]*$/.test(raw) || raw.includes('..') || (raw !== '/' && raw.endsWith('/'))) {
    throw new Error('API base path is not configured');
  }
  return raw === '/' ? '' : raw;
}

export function parseHealth(payload: unknown): HealthStatus {
  if (typeof payload !== 'object' || payload === null || Array.isArray(payload)) {
    throw new Error('Invalid health response');
  }
  const data = payload as Record<string, unknown>;
  if (Object.keys(data).length !== 1 || data.status !== 'UP') {
    throw new Error('Service unavailable');
  }
  return 'UP';
}

export async function requestHealth(basePath: string, fetcher: typeof fetch = fetch): Promise<HealthStatus> {
  const endpoint = `${resolveApiBasePath(basePath)}/actuator/health`;
  const response = await fetcher(endpoint, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    credentials: 'same-origin',
    cache: 'no-store',
    signal: AbortSignal.timeout(5000)
  });
  if (!response.ok) throw new Error('Service unavailable');
  return parseHealth(await response.json());
}
