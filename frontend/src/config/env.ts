const normalizeOrigin = (raw?: string): string => {
  let trimmed = (raw || '').trim();
  while (trimmed.endsWith('/')) {
    trimmed = trimmed.slice(0, -1);
  }
  if (!trimmed) return '';
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  // Render host properties omit the scheme; default to HTTPS in production
  return `https://${trimmed}`;
};

const BACKEND_ORIGIN = normalizeOrigin(import.meta.env.VITE_BACKEND_URL);
const EXECUTION_ORIGIN = normalizeOrigin(import.meta.env.VITE_EXECUTION_URL);

export const API_BASE_URL = BACKEND_ORIGIN ? `${BACKEND_ORIGIN}/api` : '/api';
export const WS_URL = BACKEND_ORIGIN ? `${BACKEND_ORIGIN}/ws` : '/ws';
export const EXECUTE_ENDPOINT = EXECUTION_ORIGIN ? `${EXECUTION_ORIGIN}/api/execute` : '/api/execute';
