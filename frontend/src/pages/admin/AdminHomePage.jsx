import { CalendarDays, GraduationCap, School, Users } from 'lucide-react';
import { Link } from 'react-router';
import AccountCard from '../../components/AccountCard.jsx';
import { useAuth } from '../../contexts/AuthContext.jsx';

const MODULES = [
  { to: '/admin/years', label: 'Academic years', note: 'Add a year and make it active', Icon: CalendarDays },
  { to: '/admin/classes', label: 'Classes', note: 'Homeroom teachers and enrollments', Icon: School },
  { to: '/admin/teachers', label: 'Teachers', note: 'Accounts and passwords', Icon: Users },
  { to: '/admin/students', label: 'Students', note: 'Accounts and profiles', Icon: GraduationCap },
];

export default function AdminHomePage() {
  const { user } = useAuth();
  return (
    <>
      <h1 className="text-2xl font-semibold text-navy">Administrator home</h1>
      <nav aria-label="School management" className="grid gap-3 sm:grid-cols-2">
        {MODULES.map(({ to, label, note, Icon }) => (
          <Link
            key={to}
            to={to}
            className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 transition hover:border-brand"
          >
            <Icon aria-hidden="true" className="size-6 text-brand" />
            <span>
              <span className="block font-semibold text-navy">{label}</span>
              <span className="text-sm text-slate-500">{note}</span>
            </span>
          </Link>
        ))}
      </nav>
      <AccountCard account={user.account} />
    </>
  );
}
