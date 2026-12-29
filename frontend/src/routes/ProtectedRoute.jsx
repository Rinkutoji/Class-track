import { Navigate, Outlet, useLocation } from 'react-router';
import FullPageStatus from '../components/FullPageStatus.jsx';
import { useAuth } from '../contexts/AuthContext.jsx';

export default function ProtectedRoute() {
  const { status, user, retry } = useAuth();
  const location = useLocation();

  if (status === 'loading') return <FullPageStatus message="Loading your session" busy />;
  if (status === 'unreachable') {
    return <FullPageStatus message="Cannot reach the server." onRetry={retry} />;
  }
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (user.account.mustChangePassword && location.pathname !== '/change-password') {
    return <Navigate to="/change-password" replace />;
  }
  return <Outlet />;
}
