import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { ShoppingBag, UtensilsCrossed, User, LogOut, ClipboardList } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function Navbar() {
  const { user, isAuthenticated, logout } = useAuth();
  const { totalItems, setIsOpen } = useCart();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <Link to="/" className="brand">
          <span className="brand-badge">
            <UtensilsCrossed size={20} />
          </span>
          <span>Bếp Việt SmartOrder</span>
        </Link>

        <nav className="nav-links">
          <NavLink to="/" end className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
            Thực đơn
          </NavLink>
          {isAuthenticated && (
            <>
              <NavLink to="/orders" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                Đơn hàng của tôi
              </NavLink>
              <NavLink to="/profile" className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
                Tài khoản
              </NavLink>
            </>
          )}
        </nav>

        <div className="nav-actions">
          <button
            type="button"
            className="btn btn-secondary cart-btn"
            onClick={() => setIsOpen(true)}
            aria-label="Mở giỏ hàng"
          >
            <ShoppingBag size={18} />
            <span>Giỏ hàng</span>
            <span className="cart-count">{totalItems}</span>
          </button>

          {isAuthenticated ? (
            <>
              <Link to="/orders" className="btn btn-secondary btn-sm" title="Đơn hàng của tôi">
                <ClipboardList size={16} />
              </Link>
              <Link to="/profile" className="btn btn-secondary btn-sm">
                <User size={16} />
                <span>{user?.fullName?.split(' ').pop() || 'Hồ sơ'}</span>
              </Link>
              <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout} title="Đăng xuất">
                <LogOut size={16} />
              </button>
            </>
          ) : (
            <Link to="/login" className="btn btn-primary">
              Đăng nhập
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}
