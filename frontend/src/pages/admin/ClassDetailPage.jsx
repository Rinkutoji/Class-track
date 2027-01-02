import { useState } from 'react';
import { Link, useParams } from 'react-router';
import Alert from '../../components/Alert.jsx';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import SelectField from '../../components/SelectField.jsx';
import TextField from '../../components/TextField.jsx';
import useLoad from '../../hooks/useLoad.js';
import {
  allActiveTeachers,
  endEnrollment,
  enroll,
  getClass,
  listClasses,
  listEnrollments,
  listYears,
  searchStudents,
  setHomeroom,
  updateClass,
} from '../../services/adminService.js';
import { errorMessage } from '../../utils/errors.js';

const CLASS_FIELDS = [
  { name: 'name', label: 'Class name', required: true, maxLength: 50 },
  { name: 'gradeLevel', label: 'Grade level', maxLength: 20 },
  {
    name: 'scoreListVisibility',
    label: 'Class score list shows students',
    required: true,
    options: [
      ['RANK_AND_AVERAGE', 'Rank and average'],
      ['FULL', 'Every subject score'],
      ['HIDDEN', 'Nothing'],
    ],
  },
  { name: 'status', label: 'Status', required: true, options: [['ACTIVE', 'Active'], ['INACTIVE', 'Deactivated']] },
];

const ENDED = { TRANSFERRED: 'Moved to another class', WITHDRAWN: 'Withdrawn', COMPLETED: 'Completed' };

export default function ClassDetailPage() {
  const { id } = useParams();
  // A different class starts with fresh state.
  return <ClassDetail key={id} id={id} />;
}

function ClassDetail({ id }) {
  const [editing, setEditing] = useState(false);
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);
  const page = useLoad(
    async (signal) => {
      const schoolClass = await getClass(id, signal);
      const [enrollments, teachers, years, classes] = await Promise.all([
        listEnrollments(id, signal),
        allActiveTeachers(signal),
        listYears(signal),
        listClasses(schoolClass.academicYearId, signal),
      ]);
      const year = years.find((item) => item.id === schoolClass.academicYearId);
      return { schoolClass, enrollments, teachers, year, classes };
    },
    [id],
  );

  async function run(action) {
    setFailure(null);
    setBusy(true);
    try {
      await action();
      page.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  if (!page.data) return <LoadState {...page} />;
  const { schoolClass, enrollments, teachers, year, classes } = page.data;
  const open = year.status !== 'CLOSED';
  const active = enrollments.filter((item) => item.status === 'ACTIVE');
  const ended = enrollments.filter((item) => item.status !== 'ACTIVE');
  const targets = classes.filter((item) => item.id !== schoolClass.id && item.status === 'ACTIVE');

  const homeroomOptions = [['', 'Not assigned'], ...teachers.map((t) => [t.id, `${t.account.fullName} (${t.teacherCode})`])];
  // Keep showing a homeroom teacher whose account was deactivated.
  if (schoolClass.homeroomTeacherId && !teachers.some((t) => t.id === schoolClass.homeroomTeacherId)) {
    homeroomOptions.push([schoolClass.homeroomTeacherId, `${schoolClass.homeroomTeacherName} (deactivated)`]);
  }

  return (
    <>
      <Link to={`/admin/classes?year=${year.id}`} className="inline-flex min-h-11 items-center text-sm text-brand">
        ← All classes
      </Link>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold text-navy">
          Class {schoolClass.name} <Badge tone="info">{year.name}</Badge>
        </h1>
        {open && <SecondaryButton onClick={() => setEditing(true)}>Edit class</SecondaryButton>}
      </div>
      {!open && <Alert tone="info">This academic year is closed. The class is read only.</Alert>}
      {failure && <Alert>{failure}</Alert>}
      {page.error && <LoadState {...page} />}

      {editing && (
        <RecordForm
          title="Edit class"
          fields={CLASS_FIELDS}
          initial={schoolClass}
          onCancel={() => setEditing(false)}
          onSubmit={async (values) => {
            await updateClass(schoolClass.id, values);
            setEditing(false);
            page.reload();
          }}
        />
      )}

      <Link
        to={`/classes/${schoolClass.id}/subjects`}
        className="inline-flex min-h-11 items-center rounded-lg border border-slate-300 bg-white px-3 text-sm font-medium text-navy hover:bg-slate-50"
      >
        Subjects and subject teachers
      </Link>

      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <SelectField
          label="Homeroom teacher"
          value={schoolClass.homeroomTeacherId ?? ''}
          disabled={!open || busy}
          onChange={(event) => run(() => setHomeroom(schoolClass.id, Number(event.target.value) || null))}
          options={homeroomOptions}
        />
      </section>

      <section aria-labelledby="students-heading" className="space-y-2">
        <h2 id="students-heading" className="font-semibold text-navy">
          Students ({active.length})
        </h2>
        {!active.length && <p className="text-slate-500">No students in this class yet.</p>}
        {active.length > 0 && (
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {active.map((item) => (
              <li key={item.id} className="flex flex-wrap items-center justify-between gap-2 p-4">
                <div>
                  <p className="font-medium">
                    {item.studentName} {item.accountStatus !== 'ACTIVE' && <Badge>Deactivated</Badge>}
                  </p>
                  <p className="text-sm text-slate-500">
                    {item.studentCode} · since {item.enrolledOn}
                  </p>
                </div>
                {open && (
                  <div className="flex flex-wrap items-center gap-2">
                    {targets.length > 0 && (
                      <select
                        aria-label={`Move ${item.studentName} to another class`}
                        className="min-h-11 rounded-lg border border-slate-300 bg-white px-2 text-sm"
                        value=""
                        disabled={busy}
                        onChange={(event) => {
                          const target = targets.find((c) => String(c.id) === event.target.value);
                          if (target && window.confirm(`Move ${item.studentName} to class ${target.name}?`)) {
                            run(() => endEnrollment(item.id, { status: 'TRANSFERRED', targetClassId: target.id }));
                          }
                        }}
                      >
                        <option value="">Move to…</option>
                        {targets.map((c) => (
                          <option key={c.id} value={c.id}>
                            {c.name}
                          </option>
                        ))}
                      </select>
                    )}
                    <SecondaryButton
                      danger
                      disabled={busy}
                      aria-label={`Withdraw ${item.studentName}`}
                      onClick={() => {
                        if (window.confirm(`Withdraw ${item.studentName} from this class?`)) {
                          run(() => endEnrollment(item.id, { status: 'WITHDRAWN' }));
                        }
                      }}
                    >
                      Withdraw
                    </SecondaryButton>
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>

      {open && schoolClass.status === 'ACTIVE' && (
        <AddStudent
          yearId={year.id}
          version={active.length}
          busy={busy}
          onAdd={(studentId) => run(() => enroll(schoolClass.id, studentId))}
        />
      )}

      {ended.length > 0 && (
        <section className="space-y-2">
          <h2 className="font-semibold text-navy">History</h2>
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white text-sm">
            {ended.map((item) => (
              <li key={item.id} className="p-3">
                {item.studentName} ({item.studentCode}): {ENDED[item.status]}, {item.enrolledOn} to {item.leftOn}
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  );
}

/** Finds active students who have no class in this year. */
function AddStudent({ yearId, version, busy, onAdd }) {
  const [term, setTerm] = useState('');
  const [q, setQ] = useState('');
  const found = useLoad(
    (signal) => searchStudents({ q, status: 'ACTIVE', notEnrolledInYear: yearId, size: 10 }, signal),
    [q, yearId, version],
  );

  return (
    <section aria-labelledby="add-heading" className="space-y-3 rounded-xl border border-slate-200 bg-white p-5">
      <h2 id="add-heading" className="font-semibold text-navy">
        Add students
      </h2>
      <form
        role="search"
        className="flex items-end gap-2"
        onSubmit={(event) => {
          event.preventDefault();
          setQ(term.trim());
        }}
      >
        <div className="grow">
          <TextField label="Find a student without a class" value={term} onChange={(e) => setTerm(e.target.value)} />
        </div>
        <Button type="submit">Find</Button>
      </form>
      <LoadState {...found} />
      {found.data && !found.data.items.length && (
        <p className="text-sm text-slate-500">
          No matching students without a class.{' '}
          <Link to="/admin/students" className="text-brand underline">
            Add a new student
          </Link>
        </p>
      )}
      <ul className="divide-y divide-slate-100">
        {found.data?.items.map((student) => (
          <li key={student.id} className="flex items-center justify-between gap-2 py-2">
            <span>
              {student.account.fullName} <span className="text-sm text-slate-500">{student.studentCode}</span>
            </span>
            <SecondaryButton disabled={busy} aria-label={`Add ${student.account.fullName}`} onClick={() => onAdd(student.id)}>
              Add
            </SecondaryButton>
          </li>
        ))}
      </ul>
      {found.data && found.data.meta.total > found.data.items.length && (
        <p className="text-sm text-slate-500">
          Showing {found.data.items.length} of {found.data.meta.total}. Search to narrow the list.
        </p>
      )}
    </section>
  );
}
