import { describe, expect, it, vi } from 'vitest';
import { fail, fakeApi, ok, session } from '../test/fakeApi.js';
import { api, onSessionEvents, setSession } from './apiClient.js';

const expiredToken = () => fail(401, 'UNAUTHORIZED', 'Sign in to continue');

describe('expired access token', () => {
  it('refreshes once for several requests and repeats them with the new token', async () => {
    const needsNewToken = (config) =>
      config.headers.Authorization === 'Bearer access-2' ? ok('done') : expiredToken();
    const calls = fakeApi({
      'GET /a': needsNewToken,
      'GET /b': needsNewToken,
      'POST /auth/refresh': () => ok({ ...session('ADMIN'), accessToken: 'access-2' }),
    });
    onSessionEvents({});
    setSession(session('ADMIN'));

    const [a, b] = await Promise.all([api.get('/a'), api.get('/b')]);

    expect([a.data.data, b.data.data]).toEqual(['done', 'done']);
    expect(calls.filter((call) => call.key === 'POST /auth/refresh')).toHaveLength(1);
  });

  it('reports the end of the session when the refresh is refused', async () => {
    fakeApi({
      'GET /a': expiredToken,
      'POST /auth/refresh': () => fail(401, 'SESSION_EXPIRED', 'Your session has ended'),
    });
    const expired = vi.fn();
    onSessionEvents({ expired });
    setSession(session('ADMIN'));

    await expect(api.get('/a')).rejects.toBeDefined();
    expect(expired).toHaveBeenCalledOnce();
  });

  it('does not repeat a request after a different user took over the session', async () => {
    const calls = fakeApi({
      'POST /save': expiredToken,
      'POST /auth/refresh': () => ok(session('TEACHER', { id: 99 })),
    });
    onSessionEvents({});
    setSession(session('ADMIN'));

    await expect(api.post('/save')).rejects.toBeDefined();
    expect(calls.filter((call) => call.key === 'POST /save')).toHaveLength(1);
  });

  it('never sends the access token to the sign-in endpoints', async () => {
    const calls = fakeApi({ 'POST /auth/login': () => ok(session('ADMIN')) });
    setSession(session('ADMIN'));

    await api.post('/auth/login', {});

    expect(calls[0].config.headers.Authorization).toBeUndefined();
  });
});
