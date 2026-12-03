import React from 'react';
import { BrowserRouter, Routes, Route, NavLink, Navigate } from 'react-router-dom';
import { LayoutDashboard, ShoppingBag, Utensils, Users, LogOut, Shield } from 'lucide-react';
import { AdminAuthProvider, useAdminAuth } from './context/AdminAuthContext';
import AdminLoginPage from './pages/AdminLoginPage';
import OverviewPage from './pages/OverviewPage';
import OrdersManagePage from './pages/OrdersManagePage';
import MenuManagePage from './pages/MenuManagePage';
import UsersManagePage from './pages/UsersManagePage';

function ProtectedShell() {
  const { user, isAuthenticated, isAdmin, logout } = useAdminAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="admin-layout">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <Shield size={22} color="#60a5fa" />
          <span>FoodPlatform Admin</span>
        </div>

        <nav className="sidebar-nav">
          <NavLink to="/" end className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}>
            <LayoutDashboard size={18} />
            <span>Tổng quan & Health</span>
          </NavLink>
          <NavLink to="/orders" className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}>
            <ShoppingBag size={18} />
            <span>Quản lý Đơn hàng</span>
          </NavLink>
          <NavLink to="/menu" className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}>
            <Utensils size={18} />
            <span>Quản lý Thực đơn</span>
          </NavLink>
          {isAdmin && (
            <NavLink to="/users" className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}>
              <Users size={18} />
              <span>Người dùng & Quyền</span>
            </NavLink>
          )}
        </nav>

        <button
          type="button"
          className="btn btn-secondary"
          style={{ width: '100%', marginTop: 16 }}
          onClick={logout}
        >
          <LogOut size={16} />
          <span>Đăng xuất</span>
        </button>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div style={{ fontSize: '0.9rem', color: '#64748b' }}>
            Cổng kết nối: <strong>API Gateway (:8080)</strong>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span style={{ fontWeight: 700, fontSize: '0.92rem' }}>{user?.fullName}</span>
            <span className="badge badge-CONFIRMED">{user?.role}</span>
          </div>
        </header>

        <main className="content-wrap">
          <Routes>
            <Route path="/" element={<OverviewPage />} />
            <Route path="/orders" element={<OrdersManagePage />} />
            <Route path="/menu" element={<MenuManagePage />} />
            <Route path="/users" element={<UsersManagePage />} />
          </Routes>
        </main>
      </div>
    </div>
  );
}

export default function App() {
  return (
    <AdminAuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<AdminLoginPage />} />
          <Route path="/*" element={<ProtectedShell />} />
        </Routes>
      </BrowserRouter>
    </AdminAuthProvider>
  );
}
