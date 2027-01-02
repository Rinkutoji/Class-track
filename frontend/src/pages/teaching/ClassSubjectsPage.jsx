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
import { ROLES } from '../../constants/roles.js';
import { useAuth } from '../../contexts/AuthContext.jsx';
import useLoad from '../../hooks/useLoad.js';
import { getClass } from '../../services/adminService.js';
import {
  addClassSubject,
  listClassSubjects,
  searchSubjects,
  setSubjectTeachers,
  teacherOptions,
  updateClassSubject,
} from '../../services/teachingService.js';
import { errorMessage } from '../../utils/errors.js';

const EDIT_FIELDS = [
  { name: 'coefficient', label: 'Coefficient', type: 'number', min: 0.01, step: 'any', required: true },
  { name: 'status', label: 'Status', required: true, options: [['ACTIVE', 'Active'], ['INACTIVE', 'Deactivated']] },
];

export default function ClassSubjectsPage() {
  const { classId } = useParams();
  return <ClassSubjects key={classId} classId={classId} />;
}

async function allActiveSubjects(signal) {
  const found = [];
  for (let page = 0; ; page += 1) {
    const { items, meta } = await searchSubjects({ status: 'ACTIVE', page, size: 100 }, signal);
    found.push(...items);
    if (!items.length || found.length >= meta.total) return found;
  }
}

function ClassSubjects({ classId }) {
  const { user } = useAuth();
  const [editing, setEditing] = useState(null);
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);
  const page = useLoad(
    async (signal) => {
      const [schoolClass, items, subjects, teachers] = await Promise.all([
        getClass(classId, signal),
        listClassSubjects(classId, signal),
        allActiveSubjects(signal),
        teacherOptions(signal),
      ]);
      return { schoolClass, items, subjects, teachers };
    },
    [classId],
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
  const { schoolClass, items, subjects, teachers } = page.data;
  const isAdmin = user.account.role === ROLES.ADMIN;
  // The server decides. This only hides controls that it would refuse.
  const closed = items.some((item) => item.yearClosed);
  const canManage = !closed && (isAdmin || schoolClass.homeroomTeacherId === user.teacherId);
  const unused = subjects.filter((subject) => !items.some((item) => item.subjectId === subject.id));

  return (
    <>
      <Link to={isAdmin ? `/admin/classes/${classId}` : '/teacher'} className="inline-flex min-h-11 items-center text-sm text-brand">
        ← Back
      </Link>
      <h1 className="text-2xl font-semibold text-navy">Subjects of class {schoolClass.name}</h1>
      {closed && <Alert tone="info">This academic year is closed. The class is read only.</Alert>}
      {failure && <Alert>{failure}</Alert>}
      {page.error && <LoadState {...page} />}

      {canManage && schoolClass.status === 'ACTIVE' && (
        <AddSubject
          subjects={unused}
          busy={busy}
          onAdd={(subjectId, coefficient) =>
            run(() => addClassSubject({ classId: schoolClass.id, subjectId, coefficient }))
          }
        />
      )}

      {editing && (
        <RecordForm
          key={editing.id}
          title={`Edit ${editing.subjectName}`}
          fields={EDIT_FIELDS}
          initial={editing}
          onCancel={() => setEditing(null)}
          onSubmit={async (values) => {
            await updateClassSubject(editing.id, { ...values, coefficient: Number(values.coefficient) });
            setEditing(null);
            page.reload();
          }}
        />
      )}

      {!items.length && <p className="text-slate-500">No subjects in this class yet.</p>}
      <ul className="space-y-3">
        {items.map((item) => {
          const ids = item.teachers.map((teacher) => teacher.id);
          const available = teachers.filter((teacher) => !ids.includes(teacher.id));
          return (
            <li key={item.id} className="space-y-3 rounded-xl border border-slate-200 bg-white p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h2 className="font-semibold text-navy">
                    {item.subjectName} {item.status !== 'ACTIVE' && <Badge>Deactivated</Badge>}
                  </h2>
                  <p className="text-sm text-slate-500">
                    {item.subjectCode} · coefficient {item.coefficient}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  {(item.canGrade || item.canManage) && (
                    <Link
                      to={`/class-subjects/${item.id}`}
                      aria-label={`Scores of ${item.subjectName}`}
                      className="inline-flex min-h-11 items-center rounded-lg border border-slate-300 px-3 text-sm font-medium text-navy hover:bg-slate-50"
                    >
                      Assessments and scores
                    </Link>
                  )}
                  {canManage && (
                    <SecondaryButton aria-label={`Edit ${item.subjectName}`} onClick={() => setEditing(item)}>
                      Edit
                    </SecondaryButton>
                  )}
                </div>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-sm text-slate-500">Teachers:</span>
                {!item.teachers.length && <span className="text-sm text-slate-500">none yet</span>}
                {item.teachers.map((teacher) => (
                  <span key={teacher.id} className="inline-flex items-center gap-1 rounded-full bg-slate-100 pl-3 text-sm">
                    {teacher.fullName}
                    {canManage ? (
                      <button
                        type="button"
                        className="min-h-11 min-w-11 rounded-full text-slate-500 hover:text-red-700"
                        aria-label={`Remove ${teacher.fullName} from ${item.subjectName}`}
                        disabled={busy}
                        onClick={() => {
                          if (window.confirm(`Remove ${teacher.fullName} from ${item.subjectName}?`)) {
                            run(() => setSubjectTeachers(item.id, ids.filter((id) => id !== teacher.id)));
                          }
                        }}
                      >
                        ×
                      </button>
                    ) : (
                      <span className="py-1 pr-3" />
                    )}
                  </span>
                ))}
                {canManage && available.length > 0 && (
                  <select
                    aria-label={`Add a teacher to ${item.subjectName}`}
                    className="min-h-11 rounded-lg border border-slate-300 bg-white px-2 text-sm"
                    value=""
                    disabled={busy}
                    onChange={(event) => run(() => setSubjectTeachers(item.id, [...ids, Number(event.target.value)]))}
                  >
                    <option value="">Add teacher…</option>
                    {available.map((teacher) => (
                      <option key={teacher.id} value={teacher.id}>
                        {teacher.fullName} ({teacher.teacherCode})
                      </option>
                    ))}
                  </select>
                )}
              </div>
            </li>
          );
        })}
      </ul>
    </>
  );
}

function AddSubject({ subjects, busy, onAdd }) {
  const [subjectId, setSubjectId] = useState('');
  const [coefficient, setCoefficient] = useState('1');

  return (
    <form
      aria-label="Add a subject to the class"
      className="grid items-end gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:grid-cols-[1fr_8rem_auto]"
      onSubmit={(event) => {
        event.preventDefault();
        if (subjectId) {
          onAdd(Number(subjectId), Number(coefficient));
          setSubjectId('');
        }
      }}
    >
      <SelectField
        label="Subject"
        value={subjectId}
        onChange={(event) => setSubjectId(event.target.value)}
        options={[['', 'Choose a subject'], ...subjects.map((s) => [s.id, `${s.name} (${s.code})`])]}
      />
      <TextField
        label="Coefficient"
        type="number"
        min="0.01"
        step="any"
        value={coefficient}
        onChange={(event) => setCoefficient(event.target.value)}
      />
      <Button type="submit" disabled={busy || !subjectId || !(Number(coefficient) > 0)}>
        Add
      </Button>
      <p className="text-sm text-slate-500 sm:col-span-3">
        Not in the list?{' '}
        <Link to="/subjects" className="text-brand underline">
          Create the subject first
        </Link>
      </p>
    </form>
  );
}
