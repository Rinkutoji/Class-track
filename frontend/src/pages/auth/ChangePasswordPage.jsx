import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import Alert from '../../components/Alert.jsx';
import Button from '../../components/Button.jsx';
import TextField from '../../components/TextField.jsx';
import { useAuth } from '../../contexts/AuthContext.jsx';
import { errorMessage, fieldErrors } from '../../utils/errors.js';

const EMPTY = { currentPassword: '', newPassword: '', confirmPassword: '' };

export default function ChangePasswordPage() {
  const { user, changePassword, logout } = useAuth();
  const navigate = useNavigate();
  const required = user.account.mustChangePassword;
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function submit(event) {
    event.preventDefault();
    const problems = {};
    if (!form.currentPassword) problems.currentPassword = 'Enter your current password';
    if (form.newPassword.length < 8 || !/\p{L}/u.test(form.newPassword) || !/\d/.test(form.newPassword)) {
      problems.newPassword = 'Use at least 8 characters with a letter and a digit';
    }
    if (form.confirmPassword !== form.newPassword) problems.confirmPassword = 'The passwords do not match';
    setErrors(problems);
    setFailure(null);
    if (Object.keys(problems).length) return;

    setBusy(true);
    try {
      await changePassword(form.currentPassword, form.newPassword);
      navigate('/', { replace: true });
    } catch (error) {
      setErrors(fieldErrors(error));
      setFailure(errorMessage(error));
      setBusy(false);
    }
  }

  async function signOut() {
    try {
      await logout();
    } catch (error) {
      setFailure(`Could not sign out. ${errorMessage(error)}`);
    }
  }

  return (
    <main className="flex min-h-dvh items-center justify-center px-6 py-10">
      <form onSubmit={submit} noValidate className="w-full max-w-sm space-y-4">
        <h1 className="text-2xl font-semibold text-navy">Change password</h1>
        {required && <Alert tone="info">Set your own password before you continue.</Alert>}
        {failure && <Alert>{failure}</Alert>}
        <TextField
          label="Current password"
          name="currentPassword"
          type="password"
          autoComplete="current-password"
          value={form.currentPassword}
          onChange={update}
          error={errors.currentPassword}
        />
        <TextField
          label="New password"
          name="newPassword"
          type="password"
          autoComplete="new-password"
          hint="At least 8 characters with a letter and a digit."
          value={form.newPassword}
          onChange={update}
          error={errors.newPassword}
        />
        <TextField
          label="Confirm new password"
          name="confirmPassword"
          type="password"
          autoComplete="new-password"
          value={form.confirmPassword}
          onChange={update}
          error={errors.confirmPassword}
        />
        <Button type="submit" busy={busy} className="w-full">
          Save new password
        </Button>
        <p className="text-center text-sm">
          {required ? (
            <button type="button" onClick={signOut} className="min-h-11 text-brand hover:underline">
              Sign out
            </button>
          ) : (
            <Link to="/" className="inline-flex min-h-11 items-center text-brand hover:underline">
              Cancel
            </Link>
          )}
        </p>
      </form>
    </main>
  );
}
