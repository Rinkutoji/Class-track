import { GraduationCap } from 'lucide-react';
import { useState } from 'react';
import { Navigate, useLocation } from 'react-router';
import Alert from '../../components/Alert.jsx';
import Button from '../../components/Button.jsx';
import FullPageStatus from '../../components/FullPageStatus.jsx';
import TextField from '../../components/TextField.jsx';
import { homePathFor } from '../../constants/roles.js';
import { useAuth } from '../../contexts/AuthContext.jsx';
import { errorMessage } from '../../utils/errors.js';

export default function LoginPage() {
  const { status, user, notice, login } = useAuth();
  const location = useLocation();
  const [form, setForm] = useState({ username: '', password: '' });
  const [errors, setErrors] = useState({});
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);

  if (status === 'loading') return <FullPageStatus message="Loading your session" busy />;
  if (user) {
    // Go back to the requested page only if this role owns it: on a shared computer the
    // address may be left over from the previous person. "/" picks the role's home.
    const home = homePathFor(user.account.role);
    const from = location.state?.from;
    const ownPage = from === home || from?.startsWith(`${home}/`);
    return <Navigate to={ownPage ? from : '/'} replace />;
  }

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value });

  async function submit(event) {
    event.preventDefault();
    const username = form.username.trim();
    const missing = {};
    if (!username) missing.username = 'Enter your username or student code';
    else if (!/^[A-Za-z0-9._-]+$/.test(username)) {
      missing.username = 'Use only letters, digits, dot, dash and underscore';
    }
    if (!form.password) missing.password = 'Enter your password';
    setErrors(missing);
    setFailure(null);
    if (Object.keys(missing).length) return;

    setBusy(true);
    try {
      await login(username, form.password);
    } catch (error) {
      setFailure(errorMessage(error));
      setBusy(false);
    }
  }

  return (
    <main className="flex min-h-dvh flex-col lg:flex-row">
      <section className="flex flex-col justify-center gap-4 bg-navy px-6 py-8 text-white lg:w-1/2 lg:px-16">
        <div className="flex items-center gap-3">
          <GraduationCap aria-hidden="true" className="size-9" />
          <span className="text-2xl font-semibold">ClassTrack</span>
        </div>
        <p className="max-w-md text-white/80">
          Attendance, scores and class records for teachers and students.
        </p>
      </section>

      <section className="flex flex-1 items-center justify-center px-6 py-10">
        <form onSubmit={submit} noValidate className="w-full max-w-sm space-y-4">
          <h1 className="text-2xl font-semibold text-navy">Sign in</h1>
          {notice && !failure && <Alert tone="info">{notice}</Alert>}
          {status === 'unreachable' && !failure && (
            <Alert>Cannot reach the server. You can try signing in again.</Alert>
          )}
          {failure && <Alert>{failure}</Alert>}
          <TextField
            label="Username or student code"
            name="username"
            autoComplete="username"
            autoCapitalize="none"
            spellCheck="false"
            maxLength={50}
            value={form.username}
            onChange={update}
            error={errors.username}
          />
          <TextField
            label="Password"
            name="password"
            type="password"
            autoComplete="current-password"
            maxLength={100}
            value={form.password}
            onChange={update}
            error={errors.password}
          />
          <Button type="submit" busy={busy} className="w-full">
            Sign in
          </Button>
        </form>
      </section>
    </main>
  );
}
