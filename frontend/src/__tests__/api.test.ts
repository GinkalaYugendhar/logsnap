import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ApiError, api, errorMessage, fieldErrorsOf, request, session } from '../lib/api';

interface Call {
  url: string;
  init: RequestInit & { headers: Record<string, string> };
}

const json = (status: number, body?: unknown): Response =>
  ({ ok: status >= 200 && status < 300, status, text: async () => (body === undefined ? '' : JSON.stringify(body)), json: async () => body }) as unknown as Response;

const realFetch = globalThis.fetch;
let calls: Call[] = [];

function stubFetch(handler: (url: string, init: Call['init'], n: number) => Response): void {
  calls = [];
  globalThis.fetch = (async (url: string, init: Call['init'] = { headers: {} }) => {
    calls.push({ url, init });
    return handler(url, init, calls.length);
  }) as unknown as typeof fetch;
}

beforeEach(() => session.clear());
afterEach(() => { globalThis.fetch = realFetch; });

describe('api client', () => {
  it('sends the bearer token and drops empty query parameters', async () => {
    session.write({ accessToken: 'abc', refreshToken: 'r1' });
    stubFetch(() => json(200, { ok: true }));
    const res = await api.get('/api/things', { q: 'x', empty: '', none: null, n: 0 });
    expect(res).toEqual({ ok: true });
    expect(calls[0].url).toBe('/api/things?q=x&n=0');
    expect(calls[0].init.headers.Authorization).toBe('Bearer abc');
  });

  it('does not attach a token to public calls', async () => {
    session.write({ accessToken: 'abc', refreshToken: 'r1' });
    stubFetch(() => json(200, {}));
    await api.public.post('/api/auth/login', { email: 'a@b.c', password: 'x' });
    expect(calls[0].init.headers.Authorization).toBeUndefined();
    expect(calls[0].init.body).toBe('{"email":"a@b.c","password":"x"}');
  });

  it('throws ApiError carrying the server message and field errors', async () => {
    stubFetch(() => json(400, { message: 'Validation failed', fieldErrors: { email: 'must be valid' } }));
    await expect(api.post('/api/x', {})).rejects.toMatchObject({ name: 'ApiError', status: 400, message: 'Validation failed', fieldErrors: { email: 'must be valid' } });
  });

  it('reports network failures as status 0', async () => {
    stubFetch(() => { throw new TypeError('Failed to fetch'); });
    const err = await request('/api/x').catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect((err as ApiError).status).toBe(0);
  });

  it('refreshes an expired access token once and retries the request', async () => {
    session.write({ accessToken: 'old', refreshToken: 'r1' });
    stubFetch((url, _init, n) => {
      if (url === '/api/auth/refresh') return json(200, { accessToken: 'new', refreshToken: 'r2' });
      return n === 1 ? json(401, { message: 'expired' }) : json(200, { data: 1 });
    });
    const res = await api.get('/api/secure');
    expect(res).toEqual({ data: 1 });
    expect(calls.map((c) => c.url)).toEqual(['/api/secure', '/api/auth/refresh', '/api/secure']);
    expect(calls[2].init.headers.Authorization).toBe('Bearer new');
    expect(session.get()?.refreshToken).toBe('r2');
  });

  it('signs the user out when the refresh token is rejected', async () => {
    session.write({ accessToken: 'old', refreshToken: 'bad' });
    let loggedOut = false;
    window.addEventListener('auth:logout', () => { loggedOut = true; }, { once: true });
    stubFetch((url) => (url === '/api/auth/refresh' ? json(401, { message: 'no' }) : json(401, { message: 'expired' })));
    await expect(api.get('/api/secure')).rejects.toMatchObject({ status: 401 });
    expect(session.get()).toBeNull();
    expect(loggedOut).toBe(true);
  });

  it('does not loop when the retry is also unauthorised', async () => {
    session.write({ accessToken: 'old', refreshToken: 'r1' });
    stubFetch((url) => (url === '/api/auth/refresh' ? json(200, { accessToken: 'n', refreshToken: 'r2' }) : json(401, { message: 'still no' })));
    await expect(api.get('/api/secure')).rejects.toBeInstanceOf(ApiError);
    expect(calls.filter((c) => c.url === '/api/auth/refresh')).toHaveLength(1);
  });

  it('keeps the session when the retried request fails for another reason', async () => {
    session.write({ accessToken: 'old', refreshToken: 'r1' });
    stubFetch((url, _init, n) => {
      if (url === '/api/auth/refresh') return json(200, { accessToken: 'new', refreshToken: 'r2' });
      return n === 1 ? json(401, { message: 'expired' }) : json(400, { message: 'Validation failed' });
    });
    await expect(api.post('/api/secure', {})).rejects.toMatchObject({ status: 400, message: 'Validation failed' });
    expect(session.get()?.accessToken).toBe('new');
  });
});

describe('error helpers', () => {
  it('extracts a message and field errors from anything thrown', () => {
    const e = new ApiError(400, 'Bad', { title: 'required' });
    expect(errorMessage(e)).toBe('Bad');
    expect(errorMessage('boom', 'fallback')).toBe('fallback');
    expect(fieldErrorsOf(e)).toEqual({ title: 'required' });
    expect(fieldErrorsOf(new Error('x'))).toEqual({});
  });
});
