import { useEffect, useState } from 'react';
import { API_BASE_URL, EXECUTE_ENDPOINT } from '../config/env';

const WARMUP_COOLDOWN_MS = 5 * 60 * 1000;
let lastWarmupAt = 0;

/**
 * Sends lightweight health checks to both backend-core and execution-engine
 * so sleeping free-tier services begin booting before the user signs in or runs code.
 */
export function warmUpServices(): void {
  const now = Date.now();
  if (now - lastWarmupAt < WARMUP_COOLDOWN_MS) {
    return;
  }
  lastWarmupAt = now;

  void fetch(`${API_BASE_URL}/auth/health`).catch(() => {});
  void fetch(`${EXECUTE_ENDPOINT}/health`).catch(() => {});
}

/**
 * Pings both backend services on mount to wake sleeping free-tier instances
 * early, and flags when an auth submission has been waiting >4s for a cold start.
 */
export function useBackendWarmup(isSubmitting: boolean): boolean {
  const [wakingUp, setWakingUp] = useState(false);

  useEffect(() => {
    warmUpServices();
  }, []);

  useEffect(() => {
    if (!isSubmitting) {
      setWakingUp(false);
      return;
    }

    const timer = window.setTimeout(() => {
      setWakingUp(true);
    }, 4000);

    return () => window.clearTimeout(timer);
  }, [isSubmitting]);

  return wakingUp;
}
