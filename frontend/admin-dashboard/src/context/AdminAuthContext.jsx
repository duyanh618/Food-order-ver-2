import React, { createContext, useContext, useState } from 'react';
import { adminRequest } from '../api/client';

const AdminAuthContext = createContext(null);

export function AdminAuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('admin_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem('admin_token'));

  const login = async (email, password) => {
    const res = await adminRequest('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });

    const role = res?.user?.role;
    if (role !== 'ADMIN' && role !== 'MANAGER') {
      throw new Error('Tài khoản này không có quyền truy cập trang Quản trị (yêu cầu MANAGER hoặc ADMIN).');
    }

    localStorage.setItem('admin_token', res.accessToken);
    localStorage.setItem('admin_user', JSON.stringify(res.user));
    setToken(res.accessToken);
    setUser(res.user);
    return res.user;
  };

  const logout = () => {
    localStorage.removeItem('admin_token');
    localStorage.removeItem('admin_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AdminAuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        login,
        logout
      }}
    >
      {children}
    </AdminAuthContext.Provider>
  );
}

export function useAdminAuth() {
  return useContext(AdminAuthContext);
}
