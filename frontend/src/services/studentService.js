import { api } from './apiClient.js';

export async function getStudent(id, { signal } = {}) {
  const { data } = await api.get(`/students/${id}`, { signal });
  return data.data;
}
