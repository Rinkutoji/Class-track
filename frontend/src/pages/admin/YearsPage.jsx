import { useState } from 'react';
import Alert from '../../components/Alert.jsx';
import Badge from '../../components/Badge.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import useLoad from '../../hooks/useLoad.js';
import { createYear, listYears, setYearStatus, updateYear } from '../../services/adminService.js';
import { errorMessage } from '../../utils/errors.js';
import GradingPeriods from './GradingPeriods.jsx';

const FIELDS = [
  { name: 'name', label: 'Name', required: true, maxLength: 20, placeholder: '2026-2027' },
  { name: 'startDate', label: 'Start date', type: 'date', required: true },
  { name: 'endDate', label: 'End date', type: 'date', required: true },
];

const STATUS = {
  PLANNED: { tone: 'info', label: 'Planned', action: 'Activate', next: 'ACTIVE' },
  ACTIVE: {
    tone: 'good',
    label: 'Active',
    action: 'Close',
    next: 'CLOSED',
    confirm: 'Close this year? Its classes and enrollments can no longer be changed.',
  },
  CLOSED: { tone: 'muted', label: 'Closed', action: 'Reopen', next: 'ACTIVE', confirm: 'Reopen this closed year?' },
};

export default function YearsPage() {
  const years = useLoad(listYears, []);
  const [editing, setEditing] = useState(null); // a year, or {} for a new one
  const [failure, setFailure] = useState(null);
  const [showing, setShowing] = useState(null); // the year whose grading periods are open

  async function change(year) {
    const { next, confirm } = STATUS[year.status];
    if (confirm && !window.confirm(confirm)) return;
    setFailure(null);
    try {
      await setYearStatus(year.id, next);
      years.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    }
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-semibold text-navy">Academic years</h1>
        <Button onClick={() => setEditing({})}>Add year</Button>
      </div>
      {failure && <Alert>{failure}</Alert>}
      {editing && (
        <RecordForm
          key={editing.id ?? 'new'}
          title={editing.id ? `Edit ${editing.name}` : 'New academic year'}
          fields={FIELDS}
          initial={editing}
          onCancel={() => setEditing(null)}
          onSubmit={async (values) => {
            if (editing.id) await updateYear(editing.id, values);
            else await createYear(values);
            setEditing(null);
            years.reload();
          }}
        />
      )}
      <LoadState {...years} />
      {years.data && !years.data.length && <p className="text-slate-500">No academic years yet. Add the first one.</p>}
      {years.data?.length > 0 && (
        <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
          {years.data.map((year) => (
            <li key={year.id} className="flex flex-wrap items-center justify-between gap-2 p-4">
              <div>
                <p className="font-medium">
                  {year.name} <Badge tone={STATUS[year.status].tone}>{STATUS[year.status].label}</Badge>
                </p>
                <p className="text-sm text-slate-500">
                  {year.startDate} to {year.endDate}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <SecondaryButton
                  aria-label={`Grading periods of ${year.name}`}
                  aria-expanded={showing === year.id}
                  onClick={() => setShowing(showing === year.id ? null : year.id)}
                >
                  Periods
                </SecondaryButton>
                {year.status !== 'CLOSED' && (
                  <SecondaryButton aria-label={`Edit ${year.name}`} onClick={() => setEditing(year)}>
                    Edit
                  </SecondaryButton>
                )}
                <SecondaryButton aria-label={`${STATUS[year.status].action} ${year.name}`} onClick={() => change(year)}>
                  {STATUS[year.status].action}
                </SecondaryButton>
              </div>
              {showing === year.id && <GradingPeriods year={year} />}
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
