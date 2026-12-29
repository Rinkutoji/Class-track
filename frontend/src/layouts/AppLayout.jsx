import { GraduationCap, KeyRound, LogOut } from 'lucide-react';
import { useState } from 'react';
import { Link, Outlet } from 'react-router';
import Alert from '../components/Alert.jsx';
import { ROLE_LABELS } from '../constants/roles.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { errorMessage } from '../utils/errors.js';

export default function AppLayout() {
  const { user, logout } = useAuth();
  const [error, setError] = useState(null);
  const [leaving, setLeaving] = useState(false);

  async function signOut() {
    setError(null);
    setLeaving(true);
    try {
      await logout();
    } catch (failure) {
      // Staying signed in is safer than pretending the session ended.
      setError(`Could not sign out. ${errorMessage(failure)}`);
      setLeaving(false);
    }
  }

  const linkClass =
    'inline-flex min-h-11 items-center gap-2 rounded-lg px-3 text-sm text-white/90 transition hover:bg-white/10';

  return (
    <div className="min-h-dvh">
      <header className="bg-navy text-white">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-2 px-4 py-2">
          <Link to="/" className="flex items-center gap-2 text-lg font-semibold">
            <GraduationCap aria-hidden="true" className="size-6" />
            ClassTrack
          </Link>
          <div className="flex items-center gap-1">
            <p className="mr-2 hidden text-right text-sm leading-tight sm:block">
              {user.account.fullName}
              <span className="block text-xs text-white/70">{ROLE_LABELS[user.account.role]}</span>
            </p>
            <Link to="/change-password" className={linkClass}>
              <KeyRound aria-hidden="true" className="size-4" />
              <span className="sr-only sm:not-sr-only">Change password</span>
            </Link>
            <button type="button" onClick={signOut} disabled={leaving} className={linkClass}>
              <LogOut aria-hidden="true" className="size-4" />
              <span className="sr-only sm:not-sr-only">Sign out</span>
            </button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-5xl space-y-4 px-4 py-6">
        {error && <Alert>{error}</Alert>}
        <Outlet />
      </main>
    </div>
  );
}
