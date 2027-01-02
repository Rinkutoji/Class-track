import { Outlet } from 'react-router';
import { useAuth } from '../contexts/AuthContext.jsx';
import ForbiddenPage from '../pages/ForbiddenPage.jsx';

export default function RoleRoute({ role }) {
  const { user } = useAuth();
  return [role].flat().includes(user.account.role) ? <Outlet /> : <ForbiddenPage />;
}
