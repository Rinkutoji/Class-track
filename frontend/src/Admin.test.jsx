import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import App from './App.jsx';
import { AuthProvider } from './contexts/AuthContext.jsx';
import { fail, fakeApi, ok, session } from './test/fakeApi.js';

const page = (items) => [200, { success: true, data: items, meta: { page: 0, size: 20, total: items.length } }];

const teacher = {
  id: 3,
  teacherCode: 'T003',
  specialization: null,
  account: { id: 30, username: 'dara', fullName: 'Dara Sok', status: 'ACTIVE', email: null, phone: null },
};
const student = {
  id: 7,
  studentCode: 'S007',
  activeClasses: [],
  account: { id: 70, username: 'S007', fullName: 'Nita Chan', status: 'ACTIVE' },
};
const year = { id: 1, name: '2026-2027', startDate: '2026-11-01', endDate: '2027-08-31', status: 'ACTIVE' };
const schoolClass = {
  id: 5,
  academicYearId: 1,
  name: '10A',
  gradeLevel: '10',
  scoreListVisibility: 'RANK_AND_AVERAGE',
  status: 'ACTIVE',
  homeroomTeacherId: null,
  homeroomTeacherName: null,
  studentCount: 0,
};

function open(path, routes) {
  const calls = fakeApi({ 'POST /auth/refresh': () => ok(session('ADMIN')), ...routes });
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

const classRoutes = (academicYear, enrollments = []) => ({
  'GET /classes/5': () => ok(schoolClass),
  'GET /classes/5/enrollments': () => ok(enrollments),
  'GET /teachers': () => page([teacher]),
  'GET /academic-years': () => ok([academicYear]),
  'GET /classes': () => ok([schoolClass]),
  'GET /students': () => page([student]),
});

afterEach(() => vi.restoreAllMocks());

describe('teacher accounts', () => {
  it('adds a teacher and sends empty optional fields as null', async () => {
    const { calls, user } = open('/admin/teachers', {
      'GET /teachers': () => page([]),
      'POST /teachers': () => ok(teacher),
    });

    await user.click(await screen.findByRole('button', { name: 'Add teacher' }));
    const form = screen.getByRole('form', { name: 'New teacher' });
    await user.type(within(form).getByLabelText('Username'), 'dara');
    await user.type(within(form).getByLabelText('Full name'), ' Dara Sok ');
    await user.type(within(form).getByLabelText('Teacher code'), 'T003');
    await user.type(within(form).getByLabelText('Temporary password'), 'Passw0rd-1');
    await user.click(within(form).getByRole('button', { name: 'Save' }));

    expect(await screen.findByText(/Dara Sok was added/)).toBeInTheDocument();
    expect(sent(calls, 'POST /teachers')).toEqual({
      username: 'dara',
      fullName: 'Dara Sok',
      teacherCode: 'T003',
      specialization: null,
      email: null,
      phone: null,
      password: 'Passw0rd-1',
    });
  });

  it('keeps the form open and shows why the server refused', async () => {
    const { user } = open('/admin/teachers', {
      'GET /teachers': () => page([teacher]),
      'PUT /teachers/3': () => fail(409, 'DUPLICATE', 'The teacher code T001 is already used'),
    });

    await user.click(await screen.findByRole('button', { name: 'Edit Dara Sok' }));
    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('already used');
    expect(screen.getByRole('form', { name: 'Edit Dara Sok' })).toBeInTheDocument();
  });

  it('deactivates only after confirming', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true);
    const { calls, user } = open('/admin/teachers', {
      'GET /teachers': () => page([teacher]),
      'PATCH /users/30/status': () => [204, ''],
    });

    const button = await screen.findByRole('button', { name: 'Deactivate Dara Sok' });
    await user.click(button);
    expect(calls.some((call) => call.key === 'PATCH /users/30/status')).toBe(false);
    await user.click(button);

    expect(await screen.findByText('Dara Sok is now deactivated.')).toBeInTheDocument();
    expect(sent(calls, 'PATCH /users/30/status')).toEqual({ status: 'INACTIVE' });
    expect(confirm).toHaveBeenCalledTimes(2);
  });
});

describe('a class', () => {
  it('sets the homeroom teacher and enrolls a student', async () => {
    const { calls, user } = open('/admin/classes/5', {
      ...classRoutes(year),
      'PUT /classes/5/homeroom': () => ok(schoolClass),
      'POST /classes/5/enrollments': () => ok({}),
    });

    await user.selectOptions(await screen.findByLabelText('Homeroom teacher'), '3');
    await waitFor(() => expect(sent(calls, 'PUT /classes/5/homeroom')).toEqual({ teacherId: 3 }));
    await user.click(await screen.findByRole('button', { name: 'Add Nita Chan' }));

    await waitFor(() => expect(sent(calls, 'POST /classes/5/enrollments')).toEqual({ studentId: 7 }));
  });

  it('is read only once the year is closed', async () => {
    const enrolled = {
      id: 9,
      studentId: 7,
      studentCode: 'S007',
      studentName: 'Nita Chan',
      accountStatus: 'ACTIVE',
      enrolledOn: '2026-11-02',
      status: 'ACTIVE',
    };
    open('/admin/classes/5', classRoutes({ ...year, status: 'CLOSED' }, [enrolled]));

    expect(await screen.findByText(/This academic year is closed/)).toBeInTheDocument();
    expect(screen.getByLabelText('Homeroom teacher')).toBeDisabled();
    expect(screen.queryByRole('button', { name: 'Withdraw Nita Chan' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Add students' })).not.toBeInTheDocument();
  });
});

describe('academic years', () => {
  it('shows why a year cannot be activated', async () => {
    const { user } = open('/admin/years', {
      'GET /academic-years': () => ok([{ ...year, status: 'PLANNED' }]),
      'PATCH /academic-years/1/status': () => fail(409, 'DUPLICATE', '2025-2026 is still active. Close it first'),
    });

    await user.click(await screen.findByRole('button', { name: 'Activate 2026-2027' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Close it first');
  });
});
