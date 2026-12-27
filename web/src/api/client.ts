/** The application/problem+json body of the services. */
export interface ApiProblem {
  code?: string;
  detail?: string;
  status?: number;
  title?: string;
}

export class ApiError extends Error {
  readonly status: number;
  readonly body: ApiProblem | null;

  constructor(status: number, body: ApiProblem | null) {
    super('API error ' + status + (body?.code ? ' ' + body.code : ''));
    this.status = status;
    this.body = body;
  }
}

/** A parsed response with the server clock (Date header, 1 s resolution) and the client clock at arrival. */
export interface Timed<T> {
  value: T;
  serverTimeMs: number | null;
  receivedAtMs: number;
}

export interface RequestOptions {
  body?: unknown;
  headers?: Record<string, string>;
  signal?: AbortSignal;
}

export async function apiRequest<T>(
  method: 'GET' | 'POST',
  url: string,
  token: string,
  opts: RequestOptions = {},
): Promise<Timed<T>> {
  const headers: Record<string, string> = { ...opts.headers, Authorization: 'Bearer ' + token, Accept: 'application/json' };
  if (opts.body !== undefined) headers['Content-Type'] = 'application/json';
  const response = await fetch(url, {
    method,
    headers,
    body: opts.body === undefined ? undefined : JSON.stringify(opts.body),
    signal: opts.signal,
  });
  const receivedAtMs = Date.now();
  if (!response.ok) {
    throw new ApiError(response.status, await response.json().catch(() => null));
  }
  const serverTime = Date.parse(response.headers.get('Date') ?? '');
  return {
    value: (await response.json()) as T,
    serverTimeMs: Number.isNaN(serverTime) ? null : serverTime,
    receivedAtMs,
  };
}

export async function apiGet<T>(url: string, token: string, signal?: AbortSignal): Promise<T> {
  return (await apiRequest<T>('GET', url, token, { signal })).value;
}
