import axios from 'axios';
import { STORAGE_KEYS } from '../constants';
import { triggerGlobalAlert } from '../components/modals/AlertModal';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:5000/api/v1';

export const SIGNALR_HUB_URL =
  import.meta.env.VITE_SIGNALR_HUB_URL || 'http://localhost:5000/hubs/notifications';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(STORAGE_KEYS.token);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status as number | undefined;
    const message =
      error?.response?.data?.message ||
      error?.message ||
      'An unexpected error occurred. Please try again.';

    // Show big center-screen alert for all API failures (duplicate 409, validation 400, auth 403, server 500)
    if (status === 409) {
      triggerGlobalAlert('warning', 'Duplicate / Conflict Detected', message);
    } else if (status === 400) {
      triggerGlobalAlert('error', 'Validation Error', message);
    } else if (status === 403) {
      triggerGlobalAlert('error', 'Access Denied', message);
    } else if (status === 404) {
      triggerGlobalAlert('warning', 'Not Found', message);
    } else if (status && status >= 500) {
      triggerGlobalAlert('error', 'Server Error', message);
    } else if (!status) {
      triggerGlobalAlert('error', 'Connection Error', 'Cannot reach AWE API at ' + API_BASE_URL);
    }

    return Promise.reject(error);
  },
);
