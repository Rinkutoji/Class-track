import { createStudent, searchStudents, updateStudent } from '../../services/adminService.js';
import PeoplePage from './PeoplePage.jsx';

const PROFILE = [
  { name: 'fullName', label: 'Full name', required: true, maxLength: 150 },
  {
    name: 'gender',
    label: 'Gender',
    options: [['', 'Not set'], ['FEMALE', 'Female'], ['MALE', 'Male'], ['OTHER', 'Other']],
  },
  { name: 'dateOfBirth', label: 'Date of birth', type: 'date' },
  { name: 'guardianName', label: 'Guardian name', maxLength: 150 },
  { name: 'guardianPhone', label: 'Guardian phone', maxLength: 30 },
  { name: 'address', label: 'Address', maxLength: 255 },
  { name: 'email', label: 'Email', type: 'email', maxLength: 150 },
  { name: 'phone', label: 'Phone', maxLength: 30 },
];

const CREATE = [
  {
    name: 'studentCode',
    label: 'Student code',
    required: true,
    maxLength: 20,
    autoComplete: 'off',
    hint: 'The student signs in with this code. It cannot be changed later.',
  },
  ...PROFILE,
];

export default function StudentsPage() {
  return (
    <PeoplePage
      title="Students"
      noun="student"
      search={searchStudents}
      create={createStudent}
      update={updateStudent}
      createFields={CREATE}
      editFields={PROFILE}
      toForm={(student) => ({ ...student.account, ...student, gender: student.gender ?? '', id: undefined })}
      describe={(student) => ({
        code: student.studentCode,
        detail: student.activeClasses?.join(', ') || 'no class',
      })}
    />
  );
}
