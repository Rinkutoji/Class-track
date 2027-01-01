import { useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SelectField from '../../components/SelectField.jsx';
import useLoad from '../../hooks/useLoad.js';
import { createClass, listClasses, listYears } from '../../services/adminService.js';

const FIELDS = [
  { name: 'name', label: 'Class name', required: true, maxLength: 50 },
  { name: 'gradeLevel', label: 'Grade level', maxLength: 20 },
];

export default function ClassesPage() {
  const [params, setParams] = useSearchParams();
  const [adding, setAdding] = useState(false);
  const years = useLoad(listYears, []);
  // The chosen year stays in the address, so "back" returns to it.
  const year =
    years.data?.find((item) => String(item.id) === params.get('year')) ??
    years.data?.find((item) => item.status === 'ACTIVE') ??
    years.data?.[0];
  const classes = useLoad(
    async (signal) => (year ? { yearId: year.id, items: await listClasses(year.id, signal) } : null),
    [year?.id],
  );
  const items = classes.data && classes.data.yearId === year?.id ? classes.data.items : null;
  const open = year && year.status !== 'CLOSED';

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold text-navy">Classes</h1>
        {open && <Button onClick={() => setAdding(true)}>Add class</Button>}
      </div>
      <LoadState {...years} />
      {years.data && !years.data.length && (
        <p className="text-slate-500">
          Add an <Link to="/admin/years" className="text-brand underline">academic year</Link> first.
        </p>
      )}
      {year && (
        <SelectField
          label="Academic year"
          value={year.id}
          onChange={(event) => {
            setAdding(false);
            setParams({ year: event.target.value });
          }}
          options={years.data.map((item) => [item.id, `${item.name} (${item.status.toLowerCase()})`])}
        />
      )}
      {adding && open && (
        <RecordForm
          title={`New class in ${year.name}`}
          fields={FIELDS}
          onCancel={() => setAdding(false)}
          onSubmit={async (values) => {
            await createClass({ ...values, academicYearId: year.id });
            setAdding(false);
            classes.reload();
          }}
        />
      )}
      {year && <LoadState {...classes} data={items} />}
      {items && !items.length && <p className="text-slate-500">No classes in this year yet.</p>}
      {items?.length > 0 && (
        <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
          {items.map((item) => (
            <li key={item.id}>
              <Link to={`/admin/classes/${item.id}`} className="block p-4 transition hover:bg-slate-50">
                <span className="font-medium text-navy">{item.name}</span>{' '}
                {item.status !== 'ACTIVE' && <Badge>Deactivated</Badge>}
                <span className="block text-sm text-slate-500">
                  {item.studentCount} {item.studentCount === 1 ? 'student' : 'students'} · Homeroom:{' '}
                  {item.homeroomTeacherName ?? 'not assigned'}
                </span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
