import { useState } from 'react';
import { Link, useParams } from 'react-router';
import Alert from '../../components/Alert.jsx';
import Button from '../../components/Button.jsx';
import LoadState from '../../components/LoadState.jsx';
import RecordForm from '../../components/RecordForm.jsx';
import SecondaryButton from '../../components/SecondaryButton.jsx';
import { ROLES } from '../../constants/roles.js';
import { useAuth } from '../../contexts/AuthContext.jsx';
import useLoad from '../../hooks/useLoad.js';
import {
  createAssessment,
  deleteAssessment,
  getClassSubject,
  listAssessments,
  listPeriods,
  updateAssessment,
} from '../../services/teachingService.js';
import { errorMessage } from '../../utils/errors.js';

export const TYPE_LABELS = {
  HOMEWORK: 'Homework',
  ASSIGNMENT: 'Assignment',
  QUIZ: 'Quiz',
  PARTICIPATION: 'Participation',
  MONTHLY_EXAM: 'Monthly exam',
  SEMESTER_EXAM: 'Semester exam',
};

const MONTHLY_TYPES = Object.entries(TYPE_LABELS).filter(([type]) => type !== 'SEMESTER_EXAM');

const EDIT_FIELDS = [
  { name: 'title', label: 'Title', required: true, maxLength: 150 },
  { name: 'maxScore', label: 'Maximum score', type: 'number', min: 0.01, step: 'any', required: true },
  { name: 'assessmentDate', label: 'Date', type: 'date', required: true },
];

/** A monthly assessment belongs to a month; the semester exam belongs to a semester. */
function newFields(kind, periods) {
  const wanted = kind === 'SEMESTER' ? 'SEMESTER' : 'MONTH';
  const choices = periods
    .filter((period) => period.periodType === wanted)
    .map((period) => [period.id, `${period.name} (${period.startDate} to ${period.endDate})`]);
  return [
    ...(kind === 'SEMESTER' ? [] : [{ name: 'assessmentType', label: 'Type', required: true, options: MONTHLY_TYPES }]),
    {
      name: 'gradingPeriodId',
      label: wanted === 'MONTH' ? 'Month' : 'Semester',
      required: true,
      options: [['', 'Choose'], ...choices],
    },
    ...EDIT_FIELDS,
  ];
}

export default function AssessmentsPage() {
  const { id } = useParams();
  return <Assessments key={id} id={id} />;
}

function Assessments({ id }) {
  const { user } = useAuth();
  const [form, setForm] = useState(null); // { kind: 'MONTH' | 'SEMESTER' } or { assessment }
  const [failure, setFailure] = useState(null);
  const page = useLoad(
    async (signal) => {
      const subject = await getClassSubject(id, signal);
      const [periods, assessments] = await Promise.all([
        listPeriods(subject.academicYearId, signal),
        listAssessments(id, signal),
      ]);
      return { subject, periods, assessments };
    },
    [id],
  );

  async function remove(assessment) {
    if (!window.confirm(`Delete ${assessment.title}?`)) return;
    setFailure(null);
    try {
      await deleteAssessment(assessment.id);
      page.reload();
    } catch (error) {
      setFailure(errorMessage(error));
    }
  }

  if (!page.data) return <LoadState {...page} />;
  const { subject, periods, assessments } = page.data;
  const canEdit = subject.canGrade && !subject.yearClosed;
  const accepting = canEdit && subject.status === 'ACTIVE' && subject.subjectStatus === 'ACTIVE';
  const groups = periods
    .map((period) => ({ period, items: assessments.filter((a) => a.gradingPeriodId === period.id) }))
    .filter((group) => group.items.length);

  return (
    <>
      <Link
        to={user.account.role === ROLES.ADMIN ? `/classes/${subject.classId}/subjects` : '/teacher'}
        className="inline-flex min-h-11 items-center text-sm text-brand"
      >
        ← Back
      </Link>
      <div>
        <h1 className="text-2xl font-semibold text-navy">
          {subject.subjectName} · class {subject.className}
        </h1>
        <p className="text-sm text-slate-500">{subject.academicYearName}</p>
      </div>
      {subject.yearClosed && <Alert tone="info">This academic year is closed. Scores are read only.</Alert>}
      {!periods.length && (
        <Alert tone="info">The administrator has not set up the grading periods for this year yet.</Alert>
      )}
      {failure && <Alert>{failure}</Alert>}
      {accepting && periods.length > 0 && (
        <div className="flex flex-wrap gap-2">
          <Button onClick={() => setForm({ kind: 'MONTH' })}>Add monthly work</Button>
          <SecondaryButton onClick={() => setForm({ kind: 'SEMESTER' })}>Add semester exam</SecondaryButton>
        </div>
      )}

      {form?.kind && (
        <RecordForm
          key={form.kind}
          title={form.kind === 'SEMESTER' ? 'New semester exam' : 'New monthly assessment'}
          fields={newFields(form.kind, periods)}
          initial={{ maxScore: subject.defaultMaxScore }}
          onCancel={() => setForm(null)}
          onSubmit={async (values) => {
            await createAssessment({
              assessmentType: 'SEMESTER_EXAM',
              ...values,
              classSubjectId: subject.id,
              gradingPeriodId: Number(values.gradingPeriodId),
              maxScore: Number(values.maxScore),
            });
            setForm(null);
            page.reload();
          }}
        />
      )}
      {form?.assessment && (
        <RecordForm
          key={form.assessment.id}
          title={`Edit ${form.assessment.title}`}
          fields={EDIT_FIELDS}
          initial={form.assessment}
          onCancel={() => setForm(null)}
          onSubmit={async (values) => {
            await updateAssessment(form.assessment.id, { ...values, maxScore: Number(values.maxScore) });
            setForm(null);
            page.reload();
          }}
        />
      )}

      {!assessments.length && <p className="text-slate-500">No assessments yet.</p>}
      {groups.map(({ period, items }) => (
        <section key={period.id} className="space-y-2">
          <h2 className="font-semibold text-navy">{period.name}</h2>
          <ul className="divide-y divide-slate-100 rounded-xl border border-slate-200 bg-white">
            {items.map((a) => (
              <li key={a.id} className="flex flex-wrap items-center justify-between gap-2 p-4">
                <div>
                  <Link to={`/assessments/${a.id}`} className="font-medium text-brand underline">
                    {a.title}
                  </Link>
                  <p className="text-sm text-slate-500">
                    {TYPE_LABELS[a.assessmentType]} · {a.assessmentDate} · out of {a.maxScore} · {a.scoreCount} scored
                  </p>
                </div>
                {canEdit && (
                  <div className="flex gap-2">
                    <SecondaryButton aria-label={`Edit ${a.title}`} onClick={() => setForm({ assessment: a })}>
                      Edit
                    </SecondaryButton>
                    {a.scoreCount === 0 && (
                      <SecondaryButton danger aria-label={`Delete ${a.title}`} onClick={() => remove(a)}>
                        Delete
                      </SecondaryButton>
                    )}
                  </div>
                )}
              </li>
            ))}
          </ul>
        </section>
      ))}
    </>
  );
}
