import AccountCard from '../../components/AccountCard.jsx';
import { useAuth } from '../../contexts/AuthContext.jsx';

export default function TeacherHomePage() {
  const { user } = useAuth();
  return (
    <>
      <h1 className="text-2xl font-semibold text-navy">Teacher home</h1>
      <AccountCard account={user.account} />
    </>
  );
}
