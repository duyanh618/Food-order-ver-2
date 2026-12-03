import React, { createContext, useContext, useState, useEffect } from 'react';
import { apiRequest } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('customer_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem('customer_token'));

  useEffect(() => {
    if (token && !user) {
      apiRequest('/api/users/me')
        .then((profile) => {
          setUser(profile);
          localStorage.setItem('customer_user', JSON.stringify(profile));
        })
        .catch(() => logout());
    }
  }, [token]);

  const saveSession = (authResponse) => {
    localStorage.setItem('customer_token', authResponse.accessToken);
    localStorage.setItem('customer_user', JSON.stringify(authResponse.user));
    setToken(authResponse.accessToken);
    setUser(authResponse.user);
  };

  const login = async (email, password) => {
    const res = await apiRequest('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });
    saveSession(res);
    return res.user;
  };

  const register = async (payload) => {
    const res = await apiRequest('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload)
    });
    saveSession(res);
    return res.user;
  };

  const updateUserProfile = async (payload) => {
    const updated = await apiRequest('/api/users/me', {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
    setUser(updated);
    localStorage.setItem('customer_user', JSON.stringify(updated));
    return updated;
  };

  const logout = () => {
    localStorage.removeItem('customer_token');
    localStorage.removeItem('customer_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token && user),
        login,
        register,
        updateUserProfile,
        logout
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
