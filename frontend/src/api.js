export function apiBase(value) {
  const configured = typeof value === 'string' ? value.trim() : '';
  return (configured || 'http://localhost:8080/api').replace(/\/+$/, '');
}

export class ApiError extends Error {
  constructor(message,status) {
    super(message);
    this.name='ApiError';
    this.status=status;
  }
}

export async function readApiResponse(response) {
  let data;
  try {
    data = await response.json();
  } catch {
    data = null;
  }
  if (!response.ok) {
    const detail = typeof data?.message === 'string' && data.message.trim()
      ? data.message : 'Request failed (HTTP ' + response.status + ').';
    throw new ApiError(detail,response.status);
  }
  if (data === null && response.status !== 204) {
    throw new Error('The server returned an invalid response.');
  }
  return data;
}

export async function requestJson(base, path, options = {}, token = '', fetcher = fetch) {
  const headers = new Headers(options.headers || {});
  if (!headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  if (token) headers.set('Authorization', 'Bearer ' + token);
  const response = await fetcher(base + path, {...options, headers});
  return readApiResponse(response);
}
