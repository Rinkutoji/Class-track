import { useState } from 'react';
import Alert from '../../components/Alert.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import SelectField from '../../components/SelectField.jsx';
import useLoad from '../../hooks/useLoad.js';
import { listPeriods, removePeriods, setUpPeriods } from '../../services/teachingService.js';
import { errorMessage } from '../../utils/errors.js';

/** The first day of every month that could open Semester 2. */
function monthStarts({ startDate, endDate }) {
  let [year, month] = startDate.split('-').map(Number);
  const found = [];
  for (;;) {
    month += 1;
    if (month > 12) {
      month = 1;
      year += 1;
    }
    const day = `${year}-${String(month).padStart(2, '0')}-01`;
    if (day > endDate) return found;
    found.push(day);
  }
}

const monthName = (day) =>
  new Date(`${day}T00:00:00`).toLocaleDateString('en', { month: 'long', year: 'numeric' });

export default function GradingPeriods({ year }) {
  const periods = useLoad((signal) => listPeriods(year.id, signal), [year.id]);
  const [start, setStart] = useState('');
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);
  const open = year.status !== 'CLOSED';

  async function run(action) {
    setFailure(null);
    setBusy(true);
    try {
      await action();
      periods.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  const semesters = periods.data?.filter((period) => period.periodType === 'SEMESTER') ?? [];

  return (
    <section aria-label={`Grading periods of ${year.name}`} className="w-full space-y-3 rounded-lg bg-slate-50 p-3">
      <LoadState {...periods} />
      {failure && <Alert>{failure}</Alert>}
      {periods.data && !periods.data.length && !open && <p className="text-sm text-slate-500">None were set up.</p>}
      {periods.data && !periods.data.length && open && (
        <form
          className="flex flex-wrap items-end gap-2"
          onSubmit={(event) => {
            event.preventDefault();
            if (start) run(() => setUpPeriods(year.id, start));
          }}
        >
          <div className="grow">
            <SelectField
              label="Semester 2 starts in"
              value={start}
              onChange={(event) => setStart(event.target.value)}
              options={[['', 'Choose a month'], ...monthStarts(year).map((day) => [day, monthName(day)])]}
            />
          </div>
          <Button type="submit" busy={busy} disabled={!start}>
            Create periods
          </Button>
        </form>
      )}
      {semesters.map((semester) => (
        <div key={semester.id} className="text-sm">
          <p className="font-medium text-navy">
            {semester.name}: {semester.startDate} to {semester.endDate}
          </p>
          <p className="text-slate-600">
            {periods.data
              .filter((period) => period.parentId === semester.id)
              .map((period) => period.name)
              .join(', ')}
          </p>
        </div>
      ))}
      {open && semesters.length > 0 && (
        <SecondaryButton
          danger
          disabled={busy}
          onClick={() => {
            if (window.confirm(`Remove the grading periods of ${year.name}?`)) run(() => removePeriods(year.id));
          }}
        >
          Remove periods
        </SecondaryButton>
      )}
    </section>
  );
}
