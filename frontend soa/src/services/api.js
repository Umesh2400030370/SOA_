import axios from 'axios';

// Base URL defaults to API Gateway port 8090
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8090';

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 60000,
});

// Centralized auth listener for 401 events
let onUnauthorizedCallback = null;

export const setUnauthorizedCallback = (callback) => {
  onUnauthorizedCallback = callback;
};

// Request interceptor to attach JWT token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('aegis_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Response interceptor to handle errors consistently
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const requestUrl = error?.config?.url || '';

    // Handle 401 Unauthorized: clear session, unless we are already on login endpoint
    if (status === 401 && !requestUrl.includes('/api/auth/login')) {
      if (onUnauthorizedCallback) {
        onUnauthorizedCallback();
      }
    }

    // Return custom formatted error message
    let message = 'An unexpected error occurred. Please try again.';

    if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      message = 'The server is taking too long to respond. Please try again.';
    } else if (!error.response) {
      message = 'Unable to connect to the backend server (API Gateway at ' + API_BASE_URL + '). Please check your network or verify the backend services are running.';
    } else if (error.response.data) {
      const data = error.response.data;
      if (typeof data === 'string') {
        message = data;
      } else if (data.message) {
        message = data.message;
      } else if (data.error) {
        message = data.error;
      }
    }

    error.userMessage = message;
    return Promise.reject(error);
  }
);

export default api;

