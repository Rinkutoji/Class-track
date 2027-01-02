import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import App from './App.jsx';
import { AuthProvider } from './contexts/AuthContext.jsx';
import { fail, fakeApi, ok, session } from './test/fakeApi.js';

const classSubject = {
  id: 4,
  classId: 5,
  className: '10A',
  academicYearId: 1,
  academicYearName: '2026-2027',
  yearClosed: false,
  subjectId: 2,
  subjectCode: 'MATH',
  subjectName: 'Mathematics',
  subjectStatus: 'ACTIVE',
  defaultMaxScore: 100,
  coefficient: 1,
  status: 'ACTIVE',
  teachers: [],
  canManage: true,
  canGrade: true,
};

const row = (id, name, score, version) => ({
  enrollmentId: id,
  studentCode: `S00${id}`,
  studentName: name,
  active: true,
  score,
  exempt: false,
  version,
});

const sheet = {
  assessment: {
    id: 9,
    classSubjectId: 4,
    gradingPeriodId: 3,
    gradingPeriodName: 'November 2026',
    assessmentType: 'QUIZ',
    title: 'Quiz 1',
    maxScore: 10,
    assessmentDate: '2026-11-20',
    scoreCount: 1,
  },
  classSubject,
  editable: true,
  rows: [row(1, 'Nita Chan', 8, 0), row(2, 'Sok Dara', null, null), row(3, 'Vanna Kim', null, null)],
};

function open(path, routes, role = 'TEACHER') {
  const calls = fakeApi({ 'POST /auth/refresh': () => ok(session(role)), ...routes });
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  );
  return { calls, user: userEvent.setup() };
}

const sent = (calls, key) => JSON.parse(calls.find((call) => call.key === key).config.data);

afterEach(() => vi.restoreAllMocks());

describe('teacher home', () => {
  it('lists the subjects and homeroom classes of the teacher', async () => {
    open('/teacher', {
      'GET /teaching': () =>
        ok({
          subjects: [classSubject],
          homerooms: [{ classId: 5, className: '10A', academicYearName: '2026-2027', yearClosed: false }],
        }),
    });

    expect(await screen.findByRole('link', { name: /Mathematics · class 10A/ })).toHaveAttribute(
      'href',
      '/class-subjects/4',
    );
    expect(screen.getByRole('link', { name: /subjects and teachers/ })).toHaveAttribute('href', '/classes/5/subjects');
  });
});

describe('score entry', () => {
  it('sends only what changed, and never turns a blank into zero', async () => {
    const { calls, user } = open('/assessments/9', {
      'GET /assessments/9/scores': () => ok(sheet),
      'PUT /assessments/9/scores': () => ok(sheet),
    });

    await user.type(await screen.findByLabelText('Score of Sok Dara (S002)'), '7.5');
    await user.click(screen.getByRole('button', { name: 'Save scores' }));

    expect(await screen.findByText('Saved 1 score')).toBeInTheDocument();
    expect(sent(calls, 'PUT /assessments/9/scores')).toEqual({
      reason: null,
      entries: [{ enrollmentId: 2, score: 7.5, exempt: false, version: null }],
    });
  });

  it('will not save a score above the maximum', async () => {
    const { user } = open('/assessments/9', { 'GET /assessments/9/scores': () => ok(sheet) });

    const input = await screen.findByLabelText('Score of Nita Chan (S001)');
    await user.clear(input);
    await user.type(input, '11');

    expect(screen.getByText('The maximum is 10')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Save scores' })).toBeDisabled();
  });

  it('keeps what was typed when someone else changed the score first', async () => {
    const { user } = open('/assessments/9', {
      'GET /assessments/9/scores': () => ok(sheet),
      'PUT /assessments/9/scores': () => fail(409, 'STALE_DATA', 'Someone else changed this record'),
    });

    const input = await screen.findByLabelText('Score of Nita Chan (S001)');
    await user.clear(input);
    await user.type(input, '9');
    await user.click(screen.getByRole('button', { name: 'Save scores' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Someone else changed this record');
    expect(input).toHaveValue('9');
  });
});

describe('subjects of a class', () => {
  it('lets the homeroom teacher assign a subject teacher', async () => {
    const { calls, user } = open('/classes/5/subjects', {
      // The signed-in teacher in the fake session has id 5.
      'GET /classes/5': () => ok({ id: 5, name: '10A', status: 'ACTIVE', homeroomTeacherId: 5 }),
      'GET /class-subjects': () => ok([classSubject]),
      'GET /subjects': () => [200, { success: true, data: [], meta: { page: 0, size: 100, total: 0 } }],
      'GET /teaching/teacher-options': () => ok([{ id: 8, teacherCode: 'T008', fullName: 'Rithy Ouk' }]),
      'PUT /class-subjects/4/teachers': () => ok(classSubject),
    });

    await user.selectOptions(await screen.findByLabelText('Add a teacher to Mathematics'), '8');

    expect(sent(calls, 'PUT /class-subjects/4/teachers')).toEqual({ teacherIds: [8] });
  });
});

describe('grading periods', () => {
  it('lets the administrator choose the month Semester 2 starts in', async () => {
    const { calls, user } = open(
      '/admin/years',
      {
        'GET /academic-years': () =>
          ok([{ id: 1, name: '2026-2027', startDate: '2026-11-01', endDate: '2027-08-31', status: 'ACTIVE' }]),
        'GET /grading-periods': () => ok([]),
        'POST /academic-years/1/grading-periods': () => ok([]),
      },
      'ADMIN',
    );

    await user.click(await screen.findByRole('button', { name: 'Grading periods of 2026-2027' }));
    const panel = screen.getByRole('region', { name: 'Grading periods of 2026-2027' });
    await user.selectOptions(await within(panel).findByLabelText('Semester 2 starts in'), '2027-04-01');
    await user.click(within(panel).getByRole('button', { name: 'Create periods' }));

    expect(sent(calls, 'POST /academic-years/1/grading-periods')).toEqual({ secondSemesterStart: '2027-04-01' });
  });
});
