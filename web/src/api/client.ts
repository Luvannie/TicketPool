export class ApiError extends Error {
  readonly status: number;
  readonly body: { code?: string; detail?: string } | null;

  constructor(status: number, body: { code?: string; detail?: string } | null) {
    super('API error ' + status + (body?.code ? ' ' + body.code : ''));
    this.status = status;
    this.body = body;
  }
}

export async function apiGet<T>(url: string, token: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(url, {
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/json' },
    signal,
  });
  if (!response.ok) {
    throw new ApiError(response.status, await response.json().catch(() => null));
  }
  return (await response.json()) as T;
}
