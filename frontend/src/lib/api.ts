import { createClient } from './client.js';
export const client = createClient(undefined, () => window.dispatchEvent(new Event('session-expired')));
export const api = <T,>(path: string, options: { method?: string; body?: unknown } = {}): Promise<T> => client.request(path, options);
export function query(values: Record<string, string | number | undefined>) {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => { if (value !== undefined && value !== '') params.set(key, String(value)); });
  return `?${params}`;
}
