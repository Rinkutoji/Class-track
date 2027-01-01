import { api } from './apiClient.js';

const data = (response) => response.data.data;
/** List endpoints also say how many records match, for paging. */
const paged = (response) => ({ items: response.data.data, meta: response.data.meta });

export const searchTeachers = (params, signal) => api.get('/teachers', { params, signal }).then(paged);
export const createTeacher = (body) => api.post('/teachers', body).then(data);
export const updateTeacher = (id, body) => api.put(`/teachers/${id}`, body).then(data);

export const searchStudents = (params, signal) => api.get('/students', { params, signal }).then(paged);
export const createStudent = (body) => api.post('/students', body).then(data);
export const updateStudent = (id, body) => api.put(`/students/${id}`, body).then(data);

export const setAccountStatus = (userId, status) => api.patch(`/users/${userId}/status`, { status });
export const resetPassword = (userId, password) => api.post(`/users/${userId}/reset-password`, { password });

export const listYears = (signal) => api.get('/academic-years', { signal }).then(data);
export const createYear = (body) => api.post('/academic-years', body).then(data);
export const updateYear = (id, body) => api.put(`/academic-years/${id}`, body).then(data);
export const setYearStatus = (id, status) => api.patch(`/academic-years/${id}/status`, { status }).then(data);

export const listClasses = (academicYearId, signal) =>
  api.get('/classes', { params: { academicYearId }, signal }).then(data);
export const getClass = (id, signal) => api.get(`/classes/${id}`, { signal }).then(data);
export const createClass = (body) => api.post('/classes', body).then(data);
export const updateClass = (id, body) => api.put(`/classes/${id}`, body).then(data);
export const setHomeroom = (id, teacherId) => api.put(`/classes/${id}/homeroom`, { teacherId }).then(data);

export const listEnrollments = (classId, signal) =>
  api.get(`/classes/${classId}/enrollments`, { signal }).then(data);
export const enroll = (classId, studentId) => api.post(`/classes/${classId}/enrollments`, { studentId }).then(data);
export const endEnrollment = (id, body) => api.patch(`/enrollments/${id}`, body).then(data);

/** Every active teacher, for the homeroom list. */
export async function allActiveTeachers(signal) {
  const teachers = [];
  for (let page = 0; ; page += 1) {
    const { items, meta } = await searchTeachers({ status: 'ACTIVE', page, size: 100 }, signal);
    teachers.push(...items);
    if (!items.length || teachers.length >= meta.total) return teachers;
  }
}
