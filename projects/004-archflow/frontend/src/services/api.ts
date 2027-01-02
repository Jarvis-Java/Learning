import type { Lesson } from '../types';
const API_BASE = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1';
export async function getLessons(): Promise<Lesson[]> {
  const response = await fetch(`${API_BASE}/lessons`);
  if (!response.ok) throw new Error(`Unable to load lessons (${response.status})`);
  return response.json();
}
export async function getLesson(slug: string): Promise<Lesson> {
  const response = await fetch(`${API_BASE}/lessons/${slug}`);
  if (!response.ok) throw new Error(`Unable to load lesson (${response.status})`);
  return response.json();
}
