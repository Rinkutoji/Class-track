import { Link } from 'react-router';
import AccountCard from '../../components/AccountCard.jsx';
import Badge from '../../components/Badge.jsx';
import LoadState from '../../components/LoadState.jsx';
import { useAuth } from '../../contexts/AuthContext.jsx';
import useLoad from '../../hooks/useLoad.js';
import { getTeaching } from '../../services/teachingService.js';

const CARD = 'block rounded-xl border border-slate-200 bg-white p-4 transition hover:border-brand';

export default function TeacherHomePage() {
  const { user } = useAuth();
  const teaching = useLoad(getTeaching, []);

  return (
    <>
      <h1 className="text-2xl font-semibold text-navy">Teacher home</h1>
      <LoadState {...teaching} />
      {teaching.data && (
        <>
          <section className="space-y-2">
            <h2 className="font-semibold text-navy">Subjects I teach</h2>
            {!teaching.data.subjects.length && (
              <p className="text-slate-500">No subjects yet. A homeroom teacher or the administrator assigns them.</p>
            )}
            <ul className="grid gap-3 sm:grid-cols-2">
              {teaching.data.subjects.map((item) => (
                <li key={item.id}>
                  <Link to={`/class-subjects/${item.id}`} className={CARD}>
                    <span className="block font-semibold text-navy">
                      {item.subjectName} · class {item.className}
                    </span>
                    <span className="text-sm text-slate-500">{item.academicYearName}</span>{' '}
                    {item.yearClosed && <Badge>Closed</Badge>}
                  </Link>
                </li>
              ))}
            </ul>
          </section>
          {teaching.data.homerooms.length > 0 && (
            <section className="space-y-2">
              <h2 className="font-semibold text-navy">My homeroom classes</h2>
              <ul className="grid gap-3 sm:grid-cols-2">
                {teaching.data.homerooms.map((item) => (
                  <li key={item.classId}>
                    <Link to={`/classes/${item.classId}/subjects`} className={CARD}>
                      <span className="block font-semibold text-navy">Class {item.className}</span>
                      <span className="text-sm text-slate-500">{item.academicYearName} · subjects and teachers</span>{' '}
                      {item.yearClosed && <Badge>Closed</Badge>}
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          )}
        </>
      )}
      <AccountCard account={user.account} />
    </>
  );
}
