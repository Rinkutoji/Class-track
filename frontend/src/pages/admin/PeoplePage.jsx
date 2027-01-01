import { useState } from 'react';
import Alert from '../../components/Alert.jsx';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import TextField from '../../components/TextField.jsx';
import useLoad from '../../hooks/useLoad.js';
import { resetPassword, setAccountStatus } from '../../services/adminService.js';
import { errorMessage } from '../../utils/errors.js';

const PAGE_SIZE = 20;

const PASSWORD_FIELD = {
  name: 'password',
  label: 'Temporary password',
  type: 'password',
  required: true,
  autoComplete: 'new-password',
  hint: 'At least 8 characters with a letter and a digit. It must be changed at first sign in.',
};

/** The list, search and account actions shared by the teacher and student pages. */
export default function PeoplePage({ title, noun, search, create, update, createFields, editFields, toForm, describe }) {
  const [query, setQuery] = useState({ q: '', page: 0 });
  const [term, setTerm] = useState('');
  const [open, setOpen] = useState(null); // { mode: 'create' | 'edit' | 'password', person }
  const [notice, setNotice] = useState(null);
  const [failure, setFailure] = useState(null);
  const list = useLoad((signal) => search({ ...query, size: PAGE_SIZE }, signal), [query]);

  const show = (mode, person) => {
    setNotice(null);
    setFailure(null);
    setOpen({ mode, person });
  };
  const done = (message) => {
    setOpen(null);
    setNotice(message);
    list.reload();
  };

  async function toggle(person) {
    const active = person.account.status === 'ACTIVE';
    if (active && !window.confirm(`Deactivate ${person.account.fullName}? They will be signed out.`)) return;
    setNotice(null);
    setFailure(null);
    try {
      await setAccountStatus(person.account.id, active ? 'INACTIVE' : 'ACTIVE');
      done(`${person.account.fullName} is now ${active ? 'deactivated' : 'active'}.`);
    } catch (error) {
      setFailure(errorMessage(error));
    }
  }

  const pages = list.data ? Math.max(1, Math.ceil(list.data.meta.total / PAGE_SIZE)) : 1;

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold text-navy">{title}</h1>
        <Button onClick={() => show('create')}>Add {noun}</Button>
      </div>
      {notice && <Alert tone="info">{notice}</Alert>}
      {failure && <Alert>{failure}</Alert>}

      {open?.mode === 'create' && (
        <RecordForm
          title={`New ${noun}`}
          fields={[...createFields, PASSWORD_FIELD]}
          onCancel={() => setOpen(null)}
          onSubmit={async (values) => {
            await create(values);
            done(`${values.fullName} was added. Give them the temporary password.`);
          }}
        />
      )}
      {open?.mode === 'edit' && (
        <RecordForm
          key={open.person.id}
          title={`Edit ${open.person.account.fullName}`}
          fields={editFields}
          initial={toForm(open.person)}
          onCancel={() => setOpen(null)}
          onSubmit={async (values) => {
            await update(open.person.id, values);
            done('Changes saved.');
          }}
        />
      )}
      {open?.mode === 'password' && (
        <RecordForm
          key={open.person.id}
          title={`Reset password for ${open.person.account.fullName}`}
          fields={[PASSWORD_FIELD]}
          submitLabel="Reset password"
          onCancel={() => setOpen(null)}
          onSubmit={async ({ password }) => {
            await resetPassword(open.person.account.id, password);
            done(`Password reset. Give ${open.person.account.fullName} the temporary password.`);
          }}
        />
      )}

      <form
        role="search"
        className="flex items-end gap-2"
        onSubmit={(event) => {
          event.preventDefault();
          setQuery({ q: term.trim(), page: 0 });
        }}
      >
        <div className="grow">
          <TextField label="Search by name or code" value={term} onChange={(event) => setTerm(event.target.value)} />
        </div>
        <Button type="submit">Search</Button>
      </form>

      <LoadState {...list} />
      {list.data && !list.data.items.length && <p className="text-slate-500">No {noun}s found.</p>}
      {list.data?.items.length > 0 && (
        <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
          {list.data.items.map((person) => {
            const { code, detail } = describe(person);
            const active = person.account.status === 'ACTIVE';
            return (
              <li key={person.id} className="flex flex-wrap items-center justify-between gap-2 p-4">
                <div className="min-w-0">
                  <p className="font-medium break-words">
                    {person.account.fullName} <Badge tone={active ? 'good' : 'muted'}>{active ? 'Active' : 'Deactivated'}</Badge>
                  </p>
                  <p className="text-sm break-words text-slate-500">
                    {code} · {detail}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <SecondaryButton aria-label={`Edit ${person.account.fullName}`} onClick={() => show('edit', person)}>
                    Edit
                  </SecondaryButton>
                  <SecondaryButton
                    aria-label={`Reset password of ${person.account.fullName}`}
                    onClick={() => show('password', person)}
                  >
                    Reset password
                  </SecondaryButton>
                  <SecondaryButton
                    danger={active}
                    aria-label={`${active ? 'Deactivate' : 'Activate'} ${person.account.fullName}`}
                    onClick={() => toggle(person)}
                  >
                    {active ? 'Deactivate' : 'Activate'}
                  </SecondaryButton>
                </div>
              </li>
            );
          })}
        </ul>
      )}

      {pages > 1 && (
        <nav aria-label="Pages" className="flex items-center justify-between gap-2">
          <SecondaryButton disabled={query.page === 0} onClick={() => setQuery({ ...query, page: query.page - 1 })}>
            Previous
          </SecondaryButton>
          <p className="text-sm text-slate-500">
            Page {query.page + 1} of {pages}
          </p>
          <SecondaryButton
            disabled={query.page + 1 >= pages}
            onClick={() => setQuery({ ...query, page: query.page + 1 })}
          >
            Next
          </SecondaryButton>
        </nav>
      )}
    </>
  );
}
