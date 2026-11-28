import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import authService from '../services/authService';
import { setUnauthorizedCallback } from '../services/api';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => authService.getUser());
  const [token, setToken] = useState(() => authService.getToken());
  const [loading, setLoading] = useState(true);

  // Logout handler
  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } finally {
      setUser(null);
      setToken(null);
    }
  }, []);

  // Initialize session on mount
  useEffect(() => {
    const initializeAuth = async () => {
      const storedToken = authService.getToken();
      if (!storedToken) {
        setLoading(false);
        return;
      }

      try {
        // Verify token with backend /api/auth/me
        const currentUser = await authService.getCurrentUser();
        setUser(currentUser);
        authService.setUser(currentUser);
        setToken(storedToken);
      } catch (err) {
        console.warn('Session verification failed, clearing auth:', err?.message);
        authService.clearSession();
        setUser(null);
        setToken(null);
      } finally {
        setLoading(false);
      }
    };

    // Attach 401 interceptor callback
    setUnauthorizedCallback(() => {
      logout();
    });

    initializeAuth();
  }, [logout]);

  // Login handler
  const login = async (username, password) => {
    const data = await authService.login(username, password);
    // data has: token / accessToken, refreshToken, username, role
    authService.setSession(data);
    const authToken = data.token || data.accessToken;
    setToken(authToken);

    let loggedInUser = {
      username: data.username,
      role: data.role,
    };

    // Fetch full user profile from /api/auth/me if available
    try {
      const fullProfile = await authService.getCurrentUser();
      loggedInUser = fullProfile;
      authService.setUser(fullProfile);
    } catch (err) {
      // Fallback to user info from login response
      console.warn('Could not fetch full user profile, using login token details:', err?.message);
    }

    setUser(loggedInUser);
    return loggedInUser;
  };

  const value = {
    user,
    token,
    role: user?.role,
    isAuthenticated: !!token && !!user,
    loading,
    login,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export default AuthContext;

