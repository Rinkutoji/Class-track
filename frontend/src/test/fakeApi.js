import { AxiosError } from 'axios';
import { api, setSession } from '../services/apiClient.js';

/** A stand-in for the backend, used by tests only. */
export function fakeApi(routes) {
  const calls = [];
  setSession(null);
  api.defaults.adapter = async (config) => {
    const key = `${config.method.toUpperCase()} ${config.url}`;
    calls.push({ key, config });
    const handler = routes[key];
    if (!handler) throw new Error(`No fake response for ${key}`);
    const [status, body] = await handler(config);
    const response = { status, data: body, headers: {}, config, request: {} };
    if (status >= 400) {
      throw new AxiosError('Request failed', String(status), config, {}, response);
    }
    return response;
  };
  return calls;
}

export const ok = (data) => [200, { success: true, data }];
export const fail = (status, code, message, details = []) => [
  status,
  { success: false, error: { code, message, details } },
];

export const session = (role, account = {}) => ({
  accessToken: 'access-1',
  expiresInSeconds: 900,
  user: {
    account: { id: 1, username: 'someone', fullName: 'Some One', role, mustChangePassword: false, ...account },
    teacherId: role === 'TEACHER' ? 5 : null,
    studentId: role === 'STUDENT' ? 7 : null,
  },
});
