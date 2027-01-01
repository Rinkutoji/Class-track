import { createTeacher, searchTeachers, updateTeacher } from '../../services/adminService.js';
import PeoplePage from './PeoplePage.jsx';

const PROFILE = [
  { name: 'fullName', label: 'Full name', required: true, maxLength: 150 },
  { name: 'teacherCode', label: 'Teacher code', required: true, maxLength: 20 },
  { name: 'specialization', label: 'Specialization', maxLength: 100 },
  { name: 'email', label: 'Email', type: 'email', maxLength: 150 },
  { name: 'phone', label: 'Phone', maxLength: 30 },
];

const CREATE = [{ name: 'username', label: 'Username', required: true, maxLength: 50, autoComplete: 'off' }, ...PROFILE];

export default function TeachersPage() {
  return (
    <PeoplePage
      title="Teachers"
      noun="teacher"
      search={searchTeachers}
      create={createTeacher}
      update={updateTeacher}
      createFields={CREATE}
      editFields={PROFILE}
      toForm={(teacher) => ({ ...teacher.account, ...teacher, id: undefined })}
      describe={(teacher) => ({
        code: teacher.teacherCode,
        detail: [`username ${teacher.account.username}`, teacher.specialization].filter(Boolean).join(' · '),
      })}
    />
  );
}
