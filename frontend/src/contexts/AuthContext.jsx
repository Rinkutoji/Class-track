import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { onSessionEvents, refreshSession } from '../services/apiClient.js';
import * as authService from '../services/authService.js';

const AuthContext = createContext(null);

/**
 * status: 'loading' while the saved session is checked, 'ready' once we know whether
 * someone is signed in, 'unreachable' when the server could not be asked.
 */
export function AuthProvider({ children }) {
  const [state, setState] = useState({ status: 'loading', user: null, notice: null });

  const signedIn = useCallback((user) => setState({ status: 'ready', user, notice: null }), []);
  const signedOut = useCallback((notice = null) => setState({ status: 'ready', user: null, notice }), []);

  const restore = useCallback(() => {
    setState({ status: 'loading', user: null, notice: null });
    refreshSession()
      .then((session) => signedIn(session.user))
      .catch((error) => {
        if (error.response?.status === 401) signedOut();
        else setState({ status: 'unreachable', user: null, notice: null });
      });
  }, [signedIn, signedOut]);

  useEffect(() => {
    onSessionEvents({
      refreshed: signedIn,
      expired: () => signedOut('Your session has ended. Sign in again.'),
      passwordChangeRequired: () =>
        setState((current) =>
          current.user
            ? { ...current, user: { ...current.user, account: { ...current.user.account, mustChangePassword: true } } }
            : current,
        ),
    });
    restore();
  }, [restore, signedIn, signedOut]);

  const value = useMemo(
    () => ({
      ...state,
      retry: restore,
      login: async (username, password) => signedIn(await authService.login(username, password)),
      changePassword: async (current, next) => signedIn(await authService.changePassword(current, next)),
      logout: async () => {
        await authService.logout();
        signedOut();
      },
    }),
    [state, restore, signedIn, signedOut],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
