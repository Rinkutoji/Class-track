import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import App from './App.jsx';
import { AuthProvider } from './contexts/AuthContext.jsx';
import { fail, fakeApi, ok, session } from './test/fakeApi.js';

const signedOut = () => fail(401, 'SESSION_EXPIRED', 'Your session has ended. Sign in again');
const profile = { studentCode: 'S001', gender: 'FEMALE' };

function open(path) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  );
  return userEvent.setup();
}

async function signIn(user, username = 'someone', password = 'Passw0rd-1') {
  await user.type(await screen.findByLabelText('Username or student code'), username);
  await user.type(screen.getByLabelText('Password'), password);
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
}

describe('sign in', () => {
  it.each([
    ['ADMIN', 'Administrator home'],
    ['TEACHER', 'Teacher home'],
    ['STUDENT', 'Student home'],
  ])('sends a %s to the right home page', async (role, heading) => {
    fakeApi({
      'POST /auth/refresh': signedOut,
      'POST /auth/login': () => ok(session(role)),
      'GET /students/7': () => ok(profile),
    });

    await signIn(open('/'));

    expect(await screen.findByRole('heading', { name: heading })).toBeInTheDocument();
  });

  it('checks the fields before calling the server', async () => {
    const calls = fakeApi({ 'POST /auth/refresh': signedOut });
    const user = open('/login');

    await user.click(await screen.findByRole('button', { name: 'Sign in' }));

    expect(screen.getByText('Enter your username or student code')).toBeInTheDocument();
    expect(screen.getByText('Enter your password')).toBeInTheDocument();
    expect(calls.map((call) => call.key)).toEqual(['POST /auth/refresh']);
  });

  it('shows the server message when the password is wrong', async () => {
    fakeApi({
      'POST /auth/refresh': signedOut,
      'POST /auth/login': () => fail(401, 'INVALID_CREDENTIALS', 'Invalid username or password'),
    });

    await signIn(open('/login'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid username or password');
  });
});

describe('protected pages', () => {
  it('asks an anonymous visitor to sign in', async () => {
    fakeApi({ 'POST /auth/refresh': signedOut });

    open('/admin');

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
  });

  it('restores a saved session', async () => {
    fakeApi({ 'POST /auth/refresh': () => ok(session('TEACHER')) });

    open('/teacher');

    expect(await screen.findByRole('heading', { name: 'Teacher home' })).toBeInTheDocument();
  });

  it('does not show another role its page', async () => {
    fakeApi({ 'POST /auth/refresh': () => ok(session('STUDENT')) });

    open('/admin');

    expect(
      await screen.findByRole('heading', { name: 'You do not have access to this page' }),
    ).toBeInTheDocument();
  });

  it('forces the first password change', async () => {
    fakeApi({
      'POST /auth/refresh': () => ok(session('ADMIN', { mustChangePassword: true })),
      'POST /auth/change-password': () => ok(session('ADMIN')),
    });
    const user = open('/admin');

    await user.type(await screen.findByLabelText('Current password'), 'Passw0rd-1');
    await user.type(screen.getByLabelText('New password'), 'Another-passw0rd');
    await user.type(screen.getByLabelText('Confirm new password'), 'Another-passw0rd');
    await user.click(screen.getByRole('button', { name: 'Save new password' }));

    expect(await screen.findByRole('heading', { name: 'Administrator home' })).toBeInTheDocument();
  });

  it('does not send the next user to the previous page', async () => {
    fakeApi({
      'POST /auth/refresh': signedOut,
      'POST /auth/login': () => ok(session('TEACHER')),
    });

    await signIn(open('/student'));

    expect(await screen.findByRole('heading', { name: 'Teacher home' })).toBeInTheDocument();
  });

  it('follows a sign out made in another tab', async () => {
    fakeApi({ 'POST /auth/refresh': () => ok(session('ADMIN')) });
    open('/admin');
    await screen.findByRole('heading', { name: 'Administrator home' });

    const otherTab = new BroadcastChannel('classtrack-session');
    otherTab.postMessage('signed-out');

    expect(await screen.findByText('You signed out in another tab.')).toBeInTheDocument();
    otherTab.close();
  });

  it('keeps the user signed in and says so when sign out fails', async () => {
    fakeApi({
      'POST /auth/refresh': () => ok(session('ADMIN')),
      'POST /auth/logout': () => [500, ''],
    });
    const user = open('/admin');

    await user.click(await screen.findByRole('button', { name: 'Sign out' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not sign out');
    expect(screen.getByRole('heading', { name: 'Administrator home' })).toBeInTheDocument();
  });
});
