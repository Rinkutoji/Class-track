import { api } from './apiClient.js';

const data = (response) => response.data.data;
const paged = (response) => ({ items: response.data.data, meta: response.data.meta });

export const searchSubjects = (params, signal) => api.get('/subjects', { params, signal }).then(paged);
export const createSubject = (body) => api.post('/subjects', body).then(data);
export const updateSubject = (id, body) => api.put(`/subjects/${id}`, body).then(data);
export const setSubjectStatus = (id, status) => api.patch(`/subjects/${id}/status`, { status }).then(data);

export const getTeaching = (signal) => api.get('/teaching', { signal }).then(data);
export const teacherOptions = (signal) => api.get('/teaching/teacher-options', { signal }).then(data);

export const listClassSubjects = (classId, signal) =>
  api.get('/class-subjects', { params: { classId }, signal }).then(data);
export const getClassSubject = (id, signal) => api.get(`/class-subjects/${id}`, { signal }).then(data);
export const addClassSubject = (body) => api.post('/class-subjects', body).then(data);
export const updateClassSubject = (id, body) => api.put(`/class-subjects/${id}`, body).then(data);
export const setSubjectTeachers = (id, teacherIds) =>
  api.put(`/class-subjects/${id}/teachers`, { teacherIds }).then(data);

export const listPeriods = (academicYearId, signal) =>
  api.get('/grading-periods', { params: { academicYearId }, signal }).then(data);
export const setUpPeriods = (yearId, secondSemesterStart) =>
  api.post(`/academic-years/${yearId}/grading-periods`, { secondSemesterStart }).then(data);
export const removePeriods = (yearId) => api.delete(`/academic-years/${yearId}/grading-periods`);

export const listAssessments = (classSubjectId, signal) =>
  api.get('/assessments', { params: { classSubjectId }, signal }).then(data);
export const createAssessment = (body) => api.post('/assessments', body).then(data);
export const updateAssessment = (id, body) => api.put(`/assessments/${id}`, body).then(data);
export const deleteAssessment = (id) => api.delete(`/assessments/${id}`);

export const getScoreSheet = (id, signal) => api.get(`/assessments/${id}/scores`, { signal }).then(data);
export const saveScores = (id, body) => api.put(`/assessments/${id}/scores`, body).then(data);
export const getScoreHistory = (id, signal) => api.get(`/assessments/${id}/score-history`, { signal }).then(data);
