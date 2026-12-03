import React, { useState, useEffect } from 'react';
import { Search, RefreshCw } from 'lucide-react';
import { adminRequest, formatVnd } from '../api/client';

const ORDER_STATUSES = ['PENDING', 'CONFIRMED', 'PREPARING', 'DELIVERING', 'COMPLETED', 'CANCELLED'];

export default function OrdersManagePage() {
  const [orders, setOrders] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [keyword, setKeyword] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadOrders = () => {
    setLoading(true);
    setError('');
    const params = new URLSearchParams({ page: '0', size: '30' });
    if (statusFilter) params.set('status', statusFilter);
    if (keyword.trim()) params.set('keyword', keyword.trim());

    adminRequest(`/api/orders?${params.toString()}`)
      .then((res) => setOrders(res?.items || []))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadOrders();
  }, [statusFilter]);

  const handleStatusChange = async (orderId, newStatus) => {
    let cancelReason = null;
    if (newStatus === 'CANCELLED') {
      cancelReason = window.prompt('Nhập lý do hủy đơn hàng:', 'Hết nguyên liệu / Khách yêu cầu hủy');
      if (cancelReason === null) return;
    }
    try {
      await adminRequest(`/api/orders/${orderId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({
          status: newStatus,
          ...(cancelReason ? { cancelReason } : {})
        })
      });
      loadOrders();
    } catch (err) {
      alert(err.message);
    }
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.55rem', fontWeight: 800 }}>Quản lý Đơn hàng</h1>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              loadOrders();
            }}
            style={{ display: 'flex', gap: 6 }}
          >
            <input
              type="text"
              className="form-control"
              placeholder="Mã đơn / Tên khách / SĐT..."
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
            />
            <button type="submit" className="btn btn-secondary">
              <Search size={16} />
            </button>
          </form>

          <select
            className="form-control"
            style={{ width: 'auto' }}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="">Tất cả trạng thái</option>
            {ORDER_STATUSES.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>

          <button type="button" className="btn btn-secondary" onClick={loadOrders}>
            <RefreshCw size={16} />
          </button>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        {loading ? (
          <div style={{ textAlign: 'center', padding: 36, color: '#64748b' }}>Đang tải đơn hàng...</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Mã đơn</th>
                  <th>Khách hàng</th>
                  <th>Món đặt</th>
                  <th>Tổng tiền</th>
                  <th>Thanh toán</th>
                  <th>Trạng thái</th>
                  <th>Cập nhật trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((o) => (
                  <tr key={o.id}>
                    <td style={{ fontWeight: 700 }}>{o.orderCode}</td>
                    <td>
                      <div style={{ fontWeight: 600 }}>{o.customerName}</div>
                      <div style={{ fontSize: '0.82rem', color: '#64748b' }}>{o.customerPhone}</div>
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{o.deliveryAddress}</div>
                    </td>
                    <td>
                      {(o.items || []).map((it) => (
                        <div key={it.id} style={{ fontSize: '0.85rem' }}>
                          {it.quantity}x {it.productName}
                        </div>
                      ))}
                    </td>
                    <td style={{ fontWeight: 700, color: '#ea580c' }}>{formatVnd(o.totalAmount)}</td>
                    <td style={{ fontSize: '0.84rem' }}>
                      <div>{o.paymentMethod}</div>
                      <div style={{ color: '#64748b' }}>{o.paymentStatus}</div>
                    </td>
                    <td>
                      <span className={`badge badge-${o.status}`}>{o.status}</span>
                    </td>
                    <td>
                      <select
                        className="form-control"
                        style={{ padding: '6px 10px', fontSize: '0.84rem' }}
                        value={o.status}
                        disabled={o.status === 'COMPLETED' || o.status === 'CANCELLED'}
                        onChange={(e) => handleStatusChange(o.id, e.target.value)}
                      >
                        {ORDER_STATUSES.map((st) => (
                          <option key={st} value={st}>
                            {st}
                          </option>
                        ))}
                      </select>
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
