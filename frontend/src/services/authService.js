import { api, renewSession, setSession, withSessionLock } from './apiClient.js';

function startSession({ data }) {
  setSession(data.data);
  return data.data.user;
}

export function login(username, password) {
  return withSessionLock(async () => startSession(await api.post('/auth/login', { username, password })));
}

export async function changePassword(currentPassword, newPassword) {
  // Refresh first: the session lock cannot be taken twice, so a refresh must not be
  // needed while this call holds it (hence "retried").
  await renewSession();
  return withSessionLock(async () =>
    startSession(await api.post('/auth/change-password', { currentPassword, newPassword }, { retried: true })),
  );
}

export function logout() {
  return withSessionLock(async () => {
    await api.post('/auth/logout');
    setSession(null);
  });
}
