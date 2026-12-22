/**
 * Thin fetch wrapper for the LogSnap REST API.
 * - attaches the bearer token
 * - transparently refreshes an expired access token once (rotating refresh token)
 * - throws ApiError with the backend's message and per-field validation errors
 */
import type { ApiErrorBody, FieldErrors, Tokens } from '../types/api';

const BASE: string = (import.meta.env && import.meta.env.VITE_API_URL) || '';
const STORAGE_KEY = 'logsnap.session';

export class ApiError extends Error {
  status: number;
  fieldErrors: FieldErrors | null;

  constructor(status: number, message: string, fieldErrors: FieldErrors | null = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

let memory: Tokens | null = null;
let refreshing: Promise<Tokens> | null = null;

export const session = {
  read(): Tokens | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as Tokens) : null;
    } catch {
      return null;
    }
  },
  write(tokens: Tokens): void {
    const pair: Tokens = { accessToken: tokens.accessToken, refreshToken: tokens.refreshToken };
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(pair));
    } catch {
      /* storage unavailable (private mode): the session lives until reload */
    }
    memory = pair;
  },
  clear(): void {
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      /* ignore */
    }
    memory = null;
  },
  get(): Tokens | null {
    return memory ?? (memory = session.read());
  },
};

export type QueryValue = string | number | boolean | null | undefined;
export type Params = Record<string, QueryValue>;

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  params?: Params;
  auth?: boolean;
}

function buildUrl(path: string, params?: Params): string {
  const url = `${BASE}${path}`;
  if (!params) return url;
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') qs.append(k, String(v));
  });
  const s = qs.toString();
  return s ? `${url}?${s}` : url;
}

async function parse(res: Response): Promise<unknown> {
  const text = await res.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

async function refreshTokens(): Promise<Tokens> {
  const current = session.get();
  if (!current?.refreshToken) throw new ApiError(401, 'Session expired');
  if (!refreshing) {
    refreshing = fetch(buildUrl('/api/auth/refresh'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: current.refreshToken }),
    })
      .then(async (res) => {
        if (!res.ok) throw new ApiError(res.status, 'Session expired');
        const data = (await res.json()) as Tokens;
        session.write(data);
        return data;
      })
      .finally(() => {
        refreshing = null;
      });
  }
  return refreshing;
}

export async function request<T = unknown>(
  path: string,
  { method = 'GET', body, params, auth = true }: RequestOptions = {},
  retried = false,
): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const tokens = session.get();
  if (auth && tokens?.accessToken) headers.Authorization = `Bearer ${tokens.accessToken}`;

  let res: Response;
  try {
    res = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check your connection and try again.');
  }

  if (res.status === 401 && auth && !retried && tokens?.refreshToken) {
    try {
      await refreshTokens();
    } catch {
      session.clear();
      window.dispatchEvent(new CustomEvent('auth:logout'));
      throw new ApiError(401, 'Your session has expired. Please sign in again.');
    }
    return request<T>(path, { method, body, params, auth }, true);
  }

  const data = await parse(res);
  if (!res.ok) {
    const err = (data && typeof data === 'object' ? (data as ApiErrorBody) : null);
    const message = err?.message || (typeof data === 'string' && data) || `Request failed (${res.status})`;
    throw new ApiError(res.status, message, err?.fieldErrors ?? null);
  }
  return data as T;
}

export const api = {
  get: <T>(path: string, params?: Params) => request<T>(path, { params }),
  post: <T = unknown>(path: string, body?: unknown) => request<T>(path, { method: 'POST', body: body ?? {} }),
  put: <T = unknown>(path: string, body?: unknown) => request<T>(path, { method: 'PUT', body }),
  del: <T = unknown>(path: string) => request<T>(path, { method: 'DELETE' }),
  public: {
    post: <T = unknown>(path: string, body?: unknown) => request<T>(path, { method: 'POST', body, auth: false }),
  },
};

/** Message suitable for showing to a person, from anything that was thrown. */
export function errorMessage(e: unknown, fallback = 'Something went wrong'): string {
  return e instanceof Error && e.message ? e.message : fallback;
}

/** Per-field validation messages when the server returned them. */
export function fieldErrorsOf(e: unknown): FieldErrors {
  return e instanceof ApiError && e.fieldErrors ? e.fieldErrors : {};
}
