import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { CheckCircle2, ArrowLeft } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { apiRequest, formatVnd } from '../api/client';

export default function CheckoutPage() {
  const { user, isAuthenticated } = useAuth();
  const { items, subtotal, shippingFee, clearCart } = useCart();
  const navigate = useNavigate();

  const [customerName, setCustomerName] = useState(user?.fullName || '');
  const [customerPhone, setCustomerPhone] = useState(user?.phone || '');
  const [deliveryAddress, setDeliveryAddress] = useState(user?.address || '');
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [note, setNote] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  if (!isAuthenticated) {
    return (
      <div className="container" style={{ maxWidth: 540, padding: '48px 20px', textAlign: 'center' }}>
        <div className="card">
          <h2 style={{ marginBottom: 8 }}>Vui lòng đăng nhập để đặt hàng</h2>
          <p style={{ color: '#64748b', marginBottom: 18 }}>
            Giỏ hàng của bạn vẫn được giữ nguyên sau khi đăng nhập.
          </p>
          <Link to="/login?redirect=/checkout" className="btn btn-primary">
            Đi tới trang Đăng nhập
          </Link>
        </div>
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="container" style={{ maxWidth: 540, padding: '48px 20px', textAlign: 'center' }}>
        <div className="card">
          <h2 style={{ marginBottom: 8 }}>Giỏ hàng của bạn đang trống</h2>
          <Link to="/" className="btn btn-primary" style={{ marginTop: 12 }}>
            Quay lại Thực đơn
          </Link>
        </div>
      </div>
    );
  }

  const handlePlaceOrder = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const payload = {
        customerName,
        customerPhone,
        deliveryAddress,
        paymentMethod,
        note,
        items: items.map((i) => ({
          productId: i.productId,
          quantity: i.quantity
        }))
      };

      const createdOrder = await apiRequest('/api/orders', {
        method: 'POST',
        body: JSON.stringify(payload)
      });

      clearCart();
      navigate(`/orders?created=${encodeURIComponent(createdOrder.orderCode)}`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="container" style={{ padding: '32px 20px' }}>
      <Link to="/" style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: '#64748b', marginBottom: 18 }}>
        <ArrowLeft size={16} /> Quay lại thực đơn
      </Link>

      <div style={{ display: 'grid', gridTemplateColumns: '1.2fr 0.8fr', gap: 24, alignItems: 'start' }}>
        <div className="card">
          <h2 style={{ fontSize: '1.3rem', fontWeight: 800, marginBottom: 18 }}>Thông tin giao hàng & Thanh toán</h2>
          {error && <div className="alert alert-error">{error}</div>}

          <form onSubmit={handlePlaceOrder}>
            <div className="form-group">
              <label className="form-label">Họ tên người nhận *</label>
              <input
                type="text"
                className="form-control"
                required
                value={customerName}
                onChange={(e) => setCustomerName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Số điện thoại nhận hàng *</label>
              <input
                type="text"
                className="form-control"
                required
                value={customerPhone}
                onChange={(e) => setCustomerPhone(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Địa chỉ giao hàng chi tiết *</label>
              <textarea
                className="form-control"
                rows={2}
                required
                value={deliveryAddress}
                onChange={(e) => setDeliveryAddress(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Phương thức thanh toán</label>
              <select
                className="form-control"
                value={paymentMethod}
                onChange={(e) => setPaymentMethod(e.target.value)}
              >
                <option value="COD">Thanh toán tiền mặt khi nhận hàng (COD)</option>
                <option value="BANK_TRANSFER">Chuyển khoản ngân hàng QR</option>
                <option value="E_WALLET">Ví điện tử (MoMo / ZaloPay)</option>
              </select>
            </div>

            <div className="form-group">
              <label className="form-label">Ghi chú cho bếp / tài xế</label>
              <input
                type="text"
                className="form-control"
                placeholder="Ví dụ: Ít cay, không hành, gọi trước khi giao..."
                value={note}
                onChange={(e) => setNote(e.target.value)}
              />
            </div>

            <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
              <CheckCircle2 size={18} />
              <span>{submitting ? 'Đang gửi đơn hàng...' : `Xác nhận đặt đơn (${formatVnd(subtotal + shippingFee)})`}</span>
            </button>
          </form>
        </div>

        <div className="card">
          <h3 style={{ fontSize: '1.12rem', fontWeight: 800, marginBottom: 14 }}>Tóm tắt đơn hàng</h3>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10, marginBottom: 16 }}>
            {items.map((item) => (
              <div
                key={item.productId}
                style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.92rem', paddingBottom: 8, borderBottom: '1px solid #f1f5f9' }}
              >
                <span>
                  <strong>{item.quantity}x</strong> {item.productName}
                </span>
                <span style={{ fontWeight: 600 }}>{formatVnd(item.price * item.quantity)}</span>
              </div>
            ))}
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8, color: '#64748b' }}>
            <span>Tạm tính</span>
            <span>{formatVnd(subtotal)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12, color: '#64748b' }}>
            <span>Phí giao hàng</span>
            <span>{shippingFee === 0 ? 'Miễn phí' : formatVnd(shippingFee)}</span>
          </div>
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              paddingTop: 12,
              borderTop: '1px solid #e2e8f0',
              fontSize: '1.15rem',
              fontWeight: 800
            }}
          >
            <span>Tổng thanh toán</span>
            <span style={{ color: '#ea580c' }}>{formatVnd(subtotal + shippingFee)}</span>
          </div>
        </div>
      </div>
    </div>
  );
}
