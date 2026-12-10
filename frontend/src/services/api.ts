import axios from 'axios';
import { isTokenValid } from '../utils/jwt';
import { API_BASE_URL } from '../config/env';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

const clearSessionAndRedirect = () => {
  localStorage.removeItem('token');
  localStorage.removeItem('user');
  if (!window.location.pathname.startsWith('/login') && !window.location.pathname.startsWith('/register')) {
    window.location.href = '/login';
  }
};

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  const isAuthEndpoint = config.url?.startsWith('/auth/login') || config.url?.startsWith('/auth/register');

  if (!isAuthEndpoint && token && !isTokenValid(token)) {
    clearSessionAndRedirect();
    return Promise.reject(new axios.Cancel('JWT token expired'));
  }

  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const isAuthEndpoint =
      error.config?.url?.startsWith('/auth/login') || error.config?.url?.startsWith('/auth/register');

    if (!isAuthEndpoint && (status === 401 || (status === 403 && !isTokenValid()))) {
      clearSessionAndRedirect();
    }
    return Promise.reject(error);
  }
);

export default api;
