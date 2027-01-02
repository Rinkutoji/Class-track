import { Navigate, Route, Routes } from 'react-router';
import { ROLES, homePathFor } from './constants/roles.js';
import { useAuth } from './contexts/AuthContext.jsx';
import AppLayout from './layouts/AppLayout.jsx';
import AdminHomePage from './pages/admin/AdminHomePage.jsx';
import ClassDetailPage from './pages/admin/ClassDetailPage.jsx';
import ClassesPage from './pages/admin/ClassesPage.jsx';
import StudentsPage from './pages/admin/StudentsPage.jsx';
import TeachersPage from './pages/admin/TeachersPage.jsx';
import YearsPage from './pages/admin/YearsPage.jsx';
import ChangePasswordPage from './pages/auth/ChangePasswordPage.jsx';
import LoginPage from './pages/auth/LoginPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import StudentHomePage from './pages/student/StudentHomePage.jsx';
import TeacherHomePage from './pages/teacher/TeacherHomePage.jsx';
import AssessmentsPage from './pages/teaching/AssessmentsPage.jsx';
import ClassSubjectsPage from './pages/teaching/ClassSubjectsPage.jsx';
import ScoreSheetPage from './pages/teaching/ScoreSheetPage.jsx';
import SubjectsPage from './pages/teaching/SubjectsPage.jsx';
import ProtectedRoute from './routes/ProtectedRoute.jsx';
import RoleRoute from './routes/RoleRoute.jsx';

function HomeRedirect() {
  const { user } = useAuth();
  return <Navigate to={homePathFor(user.account.role)} replace />;
}

// These guards only decide what to show. The backend checks every request itself.
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/change-password" element={<ChangePasswordPage />} />
        <Route element={<AppLayout />}>
          <Route index element={<HomeRedirect />} />
          <Route element={<RoleRoute role={ROLES.ADMIN} />}>
            <Route path="/admin" element={<AdminHomePage />} />
            <Route path="/admin/years" element={<YearsPage />} />
            <Route path="/admin/classes" element={<ClassesPage />} />
            <Route path="/admin/classes/:id" element={<ClassDetailPage />} />
            <Route path="/admin/teachers" element={<TeachersPage />} />
            <Route path="/admin/students" element={<StudentsPage />} />
          </Route>
          <Route element={<RoleRoute role={[ROLES.ADMIN, ROLES.TEACHER]} />}>
            <Route path="/subjects" element={<SubjectsPage />} />
            <Route path="/classes/:classId/subjects" element={<ClassSubjectsPage />} />
            <Route path="/class-subjects/:id" element={<AssessmentsPage />} />
            <Route path="/assessments/:id" element={<ScoreSheetPage />} />
          </Route>
          <Route element={<RoleRoute role={ROLES.TEACHER} />}>
            <Route path="/teacher" element={<TeacherHomePage />} />
          </Route>
          <Route element={<RoleRoute role={ROLES.STUDENT} />}>
            <Route path="/student" element={<StudentHomePage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
