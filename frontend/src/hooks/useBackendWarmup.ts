import { useEffect, useState } from 'react';
import { API_BASE_URL } from '../config/env';

/**
 * Pings the backend health endpoint on mount to wake sleeping free-tier instances
 * early, and flags when an auth submission has been waiting >4s for a cold start.
 */
export function useBackendWarmup(isSubmitting: boolean): boolean {
  const [wakingUp, setWakingUp] = useState(false);

  useEffect(() => {
    void fetch(`${API_BASE_URL}/auth/health`).catch(() => {});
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
