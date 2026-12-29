import { api, setSession, withSessionLock } from './apiClient.js';

function startSession({ data }) {
  setSession(data.data);
  return data.data.user;
}

export function login(username, password) {
  return withSessionLock(async () => startSession(await api.post('/auth/login', { username, password })));
}

export async function changePassword(currentPassword, newPassword) {
  return startSession(await api.post('/auth/change-password', { currentPassword, newPassword }));
}

export function logout() {
  return withSessionLock(async () => {
    await api.post('/auth/logout');
    setSession(null);
  });
}
