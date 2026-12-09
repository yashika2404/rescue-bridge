import axios from 'axios';

export function resolveBackendOrigin() {
  const rawHost = import.meta.env.VITE_BACKEND_HOST?.trim();
  if (!rawHost) return '';
  if (rawHost.startsWith('http://') || rawHost.startsWith('https://')) {
    return rawHost.replace(/\/+$/, '');
  }
  const fullHost = rawHost.includes('.') ? rawHost : `${rawHost}.onrender.com`;
  return `https://${fullHost}`;
}

const backendOrigin = resolveBackendOrigin();
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || (backendOrigin ? `${backendOrigin}/api` : '/api');

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('rescue_bridge_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      const path = window.location.pathname;
      if (path !== '/login' && path !== '/register' && path !== '/') {
        localStorage.removeItem('rescue_bridge_token');
        localStorage.removeItem('rescue_bridge_user');
        window.location.href = '/login';
      }
    }
    return Promise.reject(error);
  }
);

export function getErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  const data = err?.response?.data;
  if (data?.data && typeof data.data === 'object') {
    const firstErr = Object.values(data.data)[0];
    if (firstErr) return `${data.message}: ${firstErr}`;
  }
  return data?.message || err?.message || fallback;
}

export default api;
