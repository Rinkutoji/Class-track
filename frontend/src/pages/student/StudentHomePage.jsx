import { useEffect, useState } from 'react';
import AccountCard from '../../components/AccountCard.jsx';
import Alert from '../../components/Alert.jsx';
import Button from '../../components/Button.jsx';
import DetailList from '../../components/DetailList.jsx';
import { useAuth } from '../../contexts/AuthContext.jsx';
import { getStudent } from '../../services/studentService.js';
import { errorMessage } from '../../utils/errors.js';

const GENDERS = { MALE: 'Male', FEMALE: 'Female', OTHER: 'Other' };

export default function StudentHomePage() {
  const { user } = useAuth();
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (!user.studentId) return undefined;
    const controller = new AbortController();
    setError(null);
    getStudent(user.studentId, { signal: controller.signal })
      .then(setProfile)
      .catch((failure) => {
        if (!controller.signal.aborted) setError(errorMessage(failure));
      });
    return () => controller.abort();
  }, [user.studentId, attempt]);

  return (
    <>
      <h1 className="text-2xl font-semibold text-navy">Student home</h1>
      {!user.studentId && (
        <Alert>This account has no student profile yet. Ask the school administrator.</Alert>
      )}
      {error && (
        <div className="space-y-2">
          <Alert>{error}</Alert>
          <Button onClick={() => setAttempt((value) => value + 1)}>Try again</Button>
        </div>
      )}
      {user.studentId && !profile && !error && (
        <p role="status" className="text-slate-500">
          Loading your profile
        </p>
      )}
      {profile && (
        <DetailList
          title="Student profile"
          items={[
            ['Student code', profile.studentCode],
            ['Gender', GENDERS[profile.gender]],
            ['Date of birth', profile.dateOfBirth],
            ['Guardian', profile.guardianName],
            ['Guardian phone', profile.guardianPhone],
            ['Address', profile.address],
          ]}
        />
      )}
      <AccountCard account={user.account} />
    </>
  );
}
