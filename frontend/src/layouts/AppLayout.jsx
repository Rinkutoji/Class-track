import { GraduationCap, KeyRound, LogOut } from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router';
import Alert from '../components/Alert.jsx';
import { ROLES, ROLE_LABELS } from '../constants/roles.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { errorMessage } from '../utils/errors.js';

const NAVIGATION = {
  [ROLES.ADMIN]: {
    label: 'Administration',
    links: [
      ['/admin', 'Home'],
      ['/admin/years', 'Academic years'],
      ['/admin/classes', 'Classes'],
      ['/admin/teachers', 'Teachers'],
      ['/admin/students', 'Students'],
      ['/subjects', 'Subjects'],
    ],
  },
  [ROLES.TEACHER]: {
    label: 'Teaching',
    links: [
      ['/teacher', 'My classes'],
      ['/subjects', 'Subjects'],
    ],
  },
};

export default function AppLayout() {
  const { user, logout } = useAuth();
  const [error, setError] = useState(null);
  const [leaving, setLeaving] = useState(false);
  const navigation = NAVIGATION[user.account.role];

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
      {navigation && (
        <nav aria-label={navigation.label} className="border-b border-slate-200 bg-white">
          <ul className="mx-auto flex max-w-5xl gap-1 overflow-x-auto px-4">
            {navigation.links.map(([to, label]) => (
              <li key={to}>
                <NavLink
                  to={to}
                  end={to === '/admin' || to === '/teacher'}
                  className={({ isActive }) =>
                    `flex min-h-11 items-center border-b-2 px-3 text-sm whitespace-nowrap ${
                      isActive ? 'border-brand font-medium text-brand' : 'border-transparent text-slate-600 hover:text-navy'
                    }`
                  }
                >
                  {label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
      )}
      <main className="mx-auto max-w-5xl space-y-4 px-4 py-6">
        {error && <Alert>{error}</Alert>}
        <Outlet />
      </main>
    </div>
  );
}
