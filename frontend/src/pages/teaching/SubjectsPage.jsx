import { useState } from 'react';
import Alert from '../../components/Alert.jsx';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import Pager from '../../components/Pager.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import TextField from '../../components/TextField.jsx';
import useLoad from '../../hooks/useLoad.js';
import { createSubject, searchSubjects, setSubjectStatus, updateSubject } from '../../services/teachingService.js';
import { errorMessage } from '../../utils/errors.js';

const FIELDS = [
  { name: 'code', label: 'Code', required: true, maxLength: 20, placeholder: 'MATH' },
  { name: 'name', label: 'Name', required: true, maxLength: 100, placeholder: 'Mathematics' },
  { name: 'defaultMaxScore', label: 'Usual maximum score', type: 'number', min: 1, step: 'any', required: true },
  { name: 'description', label: 'Description', maxLength: 2000 },
];

export default function SubjectsPage() {
  const [term, setTerm] = useState('');
  const [query, setQuery] = useState({ q: '', page: 0 });
  const [editing, setEditing] = useState(null); // a subject, or {} for a new one
  const [failure, setFailure] = useState(null);
  const subjects = useLoad((signal) => searchSubjects({ ...query, size: 20 }, signal), [query.q, query.page]);

  async function toggle(subject) {
    const next = subject.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    if (next === 'INACTIVE' && !window.confirm(`Deactivate ${subject.name}? It will accept no new assessments.`)) {
      return;
    }
    setFailure(null);
    try {
      await setSubjectStatus(subject.id, next);
      subjects.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    }
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold text-navy">Subjects</h1>
        <Button onClick={() => setEditing({ defaultMaxScore: 100 })}>Add subject</Button>
      </div>
      <form
        role="search"
        className="flex items-end gap-2"
        onSubmit={(event) => {
          event.preventDefault();
          setQuery({ q: term.trim(), page: 0 });
        }}
      >
        <div className="grow">
          <TextField label="Search by code or name" value={term} onChange={(event) => setTerm(event.target.value)} />
        </div>
        <Button type="submit">Search</Button>
      </form>
      {failure && <Alert>{failure}</Alert>}
      {editing && (
        <RecordForm
          key={editing.id ?? 'new'}
          title={editing.id ? `Edit ${editing.name}` : 'New subject'}
          fields={FIELDS}
          initial={editing}
          onCancel={() => setEditing(null)}
          onSubmit={async (values) => {
            const body = { ...values, defaultMaxScore: Number(values.defaultMaxScore) };
            if (editing.id) await updateSubject(editing.id, body);
            else await createSubject(body);
            setEditing(null);
            subjects.reload();
          }}
        />
      )}
      <LoadState {...subjects} />
      {subjects.data && !subjects.data.items.length && <p className="text-slate-500">No subjects found.</p>}
      {subjects.data?.items.length > 0 && (
        <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
          {subjects.data.items.map((subject) => (
            <li key={subject.id} className="flex flex-wrap items-center justify-between gap-2 p-4">
              <div>
                <p className="font-medium">
                  {subject.name} {subject.status !== 'ACTIVE' && <Badge>Deactivated</Badge>}
                </p>
                <p className="text-sm text-slate-500">
                  {subject.code} · out of {subject.defaultMaxScore}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <SecondaryButton aria-label={`Edit ${subject.name}`} onClick={() => setEditing(subject)}>
                  Edit
                </SecondaryButton>
                <SecondaryButton
                  aria-label={`${subject.status === 'ACTIVE' ? 'Deactivate' : 'Activate'} ${subject.name}`}
                  danger={subject.status === 'ACTIVE'}
                  onClick={() => toggle(subject)}
                >
                  {subject.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                </SecondaryButton>
              </div>
            </li>
          ))}
        </ul>
      )}
      {subjects.data && (
        <Pager
          page={query.page}
          pages={Math.ceil(subjects.data.meta.total / 20)}
          onPage={(page) => setQuery({ ...query, page })}
        />
      )}
    </>
  );
}
