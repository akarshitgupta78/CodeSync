import api from './api';
import { isTokenValid } from '../utils/jwt';

export interface AuthResponse {
  token: string;
  tokenType: string;
  userId: string;
  username: string;
  email: string;
}

export const authService = {
  async login(usernameOrEmail: string, password: string): Promise<AuthResponse> {
    const res = await api.post<AuthResponse>('/auth/login', { usernameOrEmail, password });
    localStorage.setItem('token', res.data.token);
    localStorage.setItem('user', JSON.stringify(res.data));
    return res.data;
  },

  async register(username: string, email: string, password: string): Promise<AuthResponse> {
    const res = await api.post<AuthResponse>('/auth/register', { username, email, password });
    localStorage.setItem('token', res.data.token);
    localStorage.setItem('user', JSON.stringify(res.data));
    return res.data;
  },

  isTokenValid(token?: string | null): boolean {
    return isTokenValid(token);
  },

  getCurrentUser(): AuthResponse | null {
    try {
      const token = localStorage.getItem('token');
      if (!token || !isTokenValid(token)) {
        this.logout();
        return null;
      }
      const userStr = localStorage.getItem('user');
      if (!userStr) {
        this.logout();
        return null;
      }
      const parsed = JSON.parse(userStr) as AuthResponse;
      if (!parsed?.userId || !parsed?.username) {
        this.logout();
        return null;
      }
      return parsed;
    } catch {
      this.logout();
      return null;
    }
  },

  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
  }
};
