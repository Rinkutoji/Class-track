import axios from 'axios';

export const api = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  // Required by the refresh and logout endpoints as protection against cross-site requests.
  headers: { 'X-Requested-With': 'ClassTrack' },
});

/** Endpoints that work without an access token. */
const PUBLIC_PATHS = ['/auth/login', '/auth/refresh', '/auth/logout'];

// Kept in memory only, so scripts from another page or a later visit cannot read it.
let accessToken = null;
let currentUserId = null;
let listeners = {};
let pendingRefresh = null;

export function setSession(session) {
  accessToken = session?.accessToken ?? null;
  currentUserId = session?.user.account.id ?? null;
}

export function onSessionEvents(handlers) {
  listeners = handlers;
}

/**
 * Runs cookie-changing calls one at a time, also across browser tabs. A refresh token
 * works once, so two tabs refreshing together would otherwise sign the user out.
 */
export function withSessionLock(task) {
  return navigator.locks ? navigator.locks.request('classtrack-session', task) : task();
}

export function refreshSession() {
  pendingRefresh ??= withSessionLock(async () => {
    const { data } = await api.post('/auth/refresh');
    setSession(data.data);
    listeners.refreshed?.(data.data.user);
    return data.data;
  }).finally(() => {
    pendingRefresh = null;
  });
  return pendingRefresh;
}

/** Refreshes, and announces the end of the session if the server refuses. */
export async function renewSession() {
  try {
    return await refreshSession();
  } catch (error) {
    if (error.response?.status === 401) {
      setSession(null);
      listeners.expired?.();
    }
    throw error;
  }
}

api.interceptors.request.use((config) => {
  if (accessToken && !PUBLIC_PATHS.includes(config.url)) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(undefined, async (error) => {
  const { config, response } = error;
  if (response?.data?.error?.code === 'PASSWORD_CHANGE_REQUIRED') {
    listeners.passwordChangeRequired?.();
  }
  if (response?.status !== 401 || config.retried || PUBLIC_PATHS.includes(config.url)) {
    throw error;
  }

  const userBefore = currentUserId;
  try {
    await renewSession();
  } catch {
    throw error;
  }
  // Someone else signed in from another tab: do not repeat this request as them.
  if (currentUserId !== userBefore) {
    throw error;
  }
  return api({ ...config, retried: true });
});
