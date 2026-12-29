export const ROLES = { ADMIN: 'ADMIN', TEACHER: 'TEACHER', STUDENT: 'STUDENT' };

export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  TEACHER: 'Manager / Teacher',
  STUDENT: 'Student',
};

const HOME_PATHS = { ADMIN: '/admin', TEACHER: '/teacher', STUDENT: '/student' };

export const homePathFor = (role) => HOME_PATHS[role] ?? '/';
