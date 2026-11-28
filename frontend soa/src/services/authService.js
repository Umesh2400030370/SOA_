import api from './api';

const TOKEN_KEY = 'aegis_token';
const REFRESH_TOKEN_KEY = 'aegis_refresh_token';
const USER_KEY = 'aegis_user';

export const authService = {
  // Token storage helpers
  getToken: () => localStorage.getItem(TOKEN_KEY),
  getRefreshToken: () => localStorage.getItem(REFRESH_TOKEN_KEY),
  getUser: () => {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  },

  setSession: (authData) => {
    const token = authData.token || authData.accessToken;
    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
    }
    if (authData.refreshToken) {
      localStorage.setItem(REFRESH_TOKEN_KEY, authData.refreshToken);
    }
    
    // Store user info if present
    const user = {
      username: authData.username,
      role: authData.role,
    };
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  },

  setUser: (userData) => {
    localStorage.setItem(USER_KEY, JSON.stringify(userData));
  },

  clearSession: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },

  // API Calls
  login: async (username, password) => {
    const response = await api.post('/api/auth/login', { username, password });
    return response.data;
  },

  getCurrentUser: async () => {
    const response = await api.get('/api/auth/me');
    return response.data;
  },

  updateProfile: async (profileData) => {
    const response = await api.put('/api/auth/me', profileData);
    return response.data;
  },

  logout: async () => {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    try {
      if (refreshToken) {
        await api.post('/api/auth/logout', { refreshToken });
      } else {
        await api.post('/api/auth/logout');
      }
    } catch (err) {
      console.warn('Backend logout call failed or endpoint unavailable:', err?.message);
    } finally {
      authService.clearSession();
    }
  },

  logoutAll: async () => {
    try {
      const response = await api.post('/api/auth/logout-all');
      return response.data;
    } finally {
      authService.clearSession();
    }
  },

  changePassword: async (currentPassword, newPassword) => {
    const response = await api.put('/api/auth/password', {
      currentPassword,
      newPassword,
    });
    return response.data;
  },

  requestOtp: async (userData) => {
    const response = await api.post('/api/auth/register/request-otp', userData);
    return response.data;
  },

  verifyOtp: async (identifier, otp) => {
    const response = await api.post('/api/auth/register/verify-otp', {
      identifier,
      otp
    });
    return response.data;
  },

  resendOtp: async (identifier) => {
    const response = await api.post('/api/auth/register/resend-otp', {
      identifier
    });
    return response.data;
  },

  register: async (userData) => {
    const response = await api.post('/api/auth/register', userData);
    return response.data;
  },

  getUsers: async () => {
    const response = await api.get('/api/auth/users');
    return Array.isArray(response.data) ? response.data : (response.data?.content || []);
  },

  getUserById: async (id) => {
    const response = await api.get(`/api/auth/users/${id}`);
    return response.data;
  },

  updateUserStatus: async (id, active) => {
    const response = await api.put(`/api/auth/users/${id}/status`, { active });
    return response.data;
  },

  deleteUser: async (id) => {
    const response = await api.delete(`/api/auth/users/${id}`);
    return response.data;
  },
  updateUserRole: async (id, role) => {
    const response = await api.put(`/api/auth/users/${id}/role`, { role });
    return response.data;
  },
};

export default authService;
