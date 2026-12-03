import React, { useState, useEffect } from 'react';
import { adminRequest } from '../api/client';
import { useAdminAuth } from '../context/AdminAuthContext';

export default function UsersManagePage() {
  const { isAdmin } = useAdminAuth();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadUsers = () => {
    if (!isAdmin) return;
    setLoading(true);
    setError('');
    adminRequest('/api/users')
      .then((res) => setUsers(Array.isArray(res) ? res : []))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadUsers();
  }, [isAdmin]);

  const handleUpdateUser = async (userId, patch) => {
    try {
      await adminRequest(`/api/users/${userId}`, {
        method: 'PATCH',
        body: JSON.stringify(patch)
      });
      loadUsers();
    } catch (err) {
      alert(err.message);
    }
  };

  if (!isAdmin) {
    return (
      <div className="card">
        <h3>Không đủ quyền truy cập</h3>
        <p style={{ color: '#64748b', marginTop: 6 }}>
          Chỉ tài khoản có vai trò <strong>ADMIN</strong> mới được quản lý danh sách người dùng và phân quyền.
        </p>
      </div>
    );
  }

  return (
    <div>
      <h1 style={{ fontSize: '1.55rem', fontWeight: 800, marginBottom: 20 }}>Quản lý Người dùng & Phân quyền</h1>
      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        {loading ? (
          <div style={{ textAlign: 'center', padding: 36, color: '#64748b' }}>Đang tải người dùng...</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Họ tên & Email</th>
                  <th>Số điện thoại</th>
                  <th>Vai trò</th>
                  <th>Trạng thái</th>
                  <th>Khóa / Mở khóa</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>#{u.id}</td>
                    <td>
                      <div style={{ fontWeight: 700 }}>{u.fullName}</div>
                      <div style={{ fontSize: '0.84rem', color: '#64748b' }}>{u.email}</div>
                    </td>
                    <td>{u.phone || '—'}</td>
                    <td>
                      <select
                        className="form-control"
                        style={{ width: 'auto', padding: '5px 10px' }}
                        value={u.role}
                        onChange={(e) => handleUpdateUser(u.id, { role: e.target.value })}
                      >
                        <option value="CUSTOMER">CUSTOMER</option>
                        <option value="MANAGER">MANAGER</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                    </td>
                    <td>
                      <span className={`badge ${u.active ? 'badge-up' : 'badge-down'}`}>
                        {u.active ? 'Hoạt động' : 'Đã khóa'}
                      </span>
                    </td>
                    <td>
                      <button
                        type="button"
                        className={`btn btn-sm ${u.active ? 'btn-danger' : 'btn-secondary'}`}
                        onClick={() => handleUpdateUser(u.id, { active: !u.active })}
                      >
                        {u.active ? 'Khóa tài khoản' : 'Mở khóa'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
