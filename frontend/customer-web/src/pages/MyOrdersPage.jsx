import React, { useState, useEffect } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { RefreshCw, XCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { apiRequest, formatVnd } from '../api/client';

const STATUS_LABELS = {
  PENDING: 'Chờ xác nhận',
  CONFIRMED: 'Đã xác nhận',
  PREPARING: 'Đang chế biến',
  DELIVERING: 'Đang giao hàng',
  COMPLETED: 'Hoàn thành',
  CANCELLED: 'Đã hủy'
};

export default function MyOrdersPage() {
  const { isAuthenticated } = useAuth();
  const [searchParams] = useSearchParams();
  const newlyCreatedCode = searchParams.get('created');

  const [orders, setOrders] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchOrders = () => {
    if (!isAuthenticated) return;
    setLoading(true);
    setError('');
    const query = statusFilter ? `?status=${statusFilter}&page=0&size=20` : '?page=0&size=20';
    apiRequest(`/api/orders/my${query}`)
      .then((res) => setOrders(res?.items || []))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    fetchOrders();
  }, [isAuthenticated, statusFilter]);

  const handleCancelOrder = async (orderId) => {
    const reason = window.prompt('Nhập lý do hủy đơn hàng:', 'Thay đổi nhu cầu đặt món');
    if (reason === null) return;
    try {
      await apiRequest(`/api/orders/${orderId}/cancel`, {
        method: 'POST',
        body: JSON.stringify({ reason })
      });
      fetchOrders();
    } catch (err) {
      alert(err.message);
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="container" style={{ maxWidth: 520, padding: '48px 20px', textAlign: 'center' }}>
        <div className="card">
          <h2 style={{ marginBottom: 10 }}>Đăng nhập để xem lịch sử đơn hàng</h2>
          <Link to="/login?redirect=/orders" className="btn btn-primary">
            Đăng nhập ngay
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="container" style={{ padding: '32px 20px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20, flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h1 style={{ fontSize: '1.6rem', fontWeight: 800 }}>Đơn hàng của tôi</h1>
          <p style={{ color: '#64748b', fontSize: '0.92rem' }}>Theo dõi tiến độ xử lý và giao hàng theo thời gian thực</p>
        </div>
        <div style={{ display: 'flex', gap: 10 }}>
          <select
            className="form-control"
            style={{ width: 'auto' }}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </select>
          <button type="button" className="btn btn-secondary" onClick={fetchOrders}>
            <RefreshCw size={16} /> Làm mới
          </button>
        </div>
      </div>

      {newlyCreatedCode && (
        <div className="alert alert-success">
          Đặt hàng thành công! Mã đơn hàng của bạn là <strong>{newlyCreatedCode}</strong>.
        </div>
      )}

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <div style={{ textAlign: 'center', padding: 40, color: '#64748b' }}>Đang tải danh sách đơn hàng...</div>
      ) : orders.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 48 }}>
          <p style={{ fontWeight: 700, marginBottom: 8 }}>Bạn chưa có đơn hàng nào</p>
          <Link to="/" className="btn btn-primary">
            Khám phá thực đơn ngay
          </Link>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 18 }}>
          {orders.map((order) => (
            <div key={order.id} className="card">
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 10,
                  paddingBottom: 12,
                  borderBottom: '1px solid #f1f5f9',
                  marginBottom: 12
                }}
              >
                <div>
                  <span style={{ fontWeight: 800, fontSize: '1.05rem', marginRight: 10 }}>{order.orderCode}</span>
                  <span className={`status-badge status-${order.status}`}>
                    {STATUS_LABELS[order.status] || order.status}
                  </span>
                </div>
                <div style={{ fontSize: '0.86rem', color: '#64748b' }}>
                  Ngày đặt: {new Date(order.createdAt).toLocaleString('vi-VN')}
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginBottom: 14 }}>
                {(order.items || []).map((item) => (
                  <div key={item.id} style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.93rem' }}>
                    <span>
                      <strong>{item.quantity}x</strong> {item.productName}
                    </span>
                    <span>{formatVnd(item.lineTotal)}</span>
                  </div>
                ))}
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 12,
                  paddingTop: 12,
                  borderTop: '1px solid #f1f5f9'
                }}
              >
                <div style={{ fontSize: '0.88rem', color: '#64748b' }}>
                  Giao tới: <strong>{order.deliveryAddress}</strong> ({order.paymentMethod})
                  {order.cancelReason && (
                    <div style={{ color: '#dc2626', marginTop: 4 }}>Lý do hủy: {order.cancelReason}</div>
                  )}
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                  <div style={{ fontWeight: 800, fontSize: '1.1rem', color: '#ea580c' }}>
                    Tổng: {formatVnd(order.totalAmount)}
                  </div>
                  {(order.status === 'PENDING' || order.status === 'CONFIRMED') && (
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => handleCancelOrder(order.id)}
                    >
                      <XCircle size={15} /> Hủy đơn
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
