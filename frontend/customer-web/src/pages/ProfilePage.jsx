import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Save } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { user, isAuthenticated, updateUserProfile } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [address, setAddress] = useState(user?.address || '');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  if (!isAuthenticated) {
    return (
      <div className="container" style={{ maxWidth: 500, padding: '48px 20px', textAlign: 'center' }}>
        <div className="card">
          <h2 style={{ marginBottom: 12 }}>Bạn chưa đăng nhập</h2>
          <Link to="/login?redirect=/profile" className="btn btn-primary">
            Đăng nhập
          </Link>
        </div>
      </div>
    );
  }

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setMessage('');
    setError('');
    try {
      await updateUserProfile({ fullName, phone, address });
      setMessage('Đã cập nhật thông tin tài khoản thành công!');
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="container" style={{ maxWidth: 620, padding: '36px 20px' }}>
      <div className="card">
        <h2 style={{ fontSize: '1.4rem', fontWeight: 800, marginBottom: 6 }}>Hồ sơ cá nhân</h2>
        <p style={{ color: '#64748b', fontSize: '0.9rem', marginBottom: 20 }}>
          Email: <strong>{user?.email}</strong> • Vai trò: <strong>{user?.role}</strong>
        </p>

        {message && <div className="alert alert-success">{message}</div>}
        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSave}>
          <div className="form-group">
            <label className="form-label">Họ và tên</label>
            <input
              type="text"
              className="form-control"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Số điện thoại</label>
            <input
              type="text"
              className="form-control"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Địa chỉ giao hàng mặc định</label>
            <textarea
              className="form-control"
              rows={3}
              value={address}
              onChange={(e) => setAddress(e.target.value)}
            />
          </div>

          <button type="submit" className="btn btn-primary" disabled={saving}>
            <Save size={16} />
            <span>{saving ? 'Đang lưu...' : 'Lưu thay đổi'}</span>
          </button>
        </form>
      </div>
    </div>
  );
}
