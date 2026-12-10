export interface JwtPayload {
  sub?: string;
  userId?: string;
  exp?: number;
  iat?: number;
}

/**
 * Decode a JWT payload using Base64URL-safe decoding.
 */
export function decodeJwtPayload(token: string): JwtPayload | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;

    // Convert Base64URL (-, _) to standard Base64 (+, /) and add padding
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    const json = atob(padded);
    return JSON.parse(json) as JwtPayload;
  } catch {
    return null;
  }
}

/**
 * Return the JWT expiration timestamp in milliseconds, or null if absent/invalid.
 */
export function getTokenExpiryMs(token?: string | null): number | null {
  const t = token ?? localStorage.getItem('token');
  if (!t) return null;

  const payload = decodeJwtPayload(t);
  if (!payload) return null;
  if (typeof payload.exp !== 'number') return null;

  return payload.exp * 1000;
}

/**
 * Check whether the given (or stored) JWT is structurally valid and not expired.
 */
export function isTokenValid(token?: string | null): boolean {
  const t = token ?? localStorage.getItem('token');
  if (!t) return false;

  const payload = decodeJwtPayload(t);
  if (!payload) return false;
  if (typeof payload.exp !== 'number') return true;

  return payload.exp * 1000 > Date.now();
}
