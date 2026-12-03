import React from 'react';
import { useNavigate } from 'react-router-dom';
import { X, Plus, Minus, Trash2, ShoppingBag, ArrowRight } from 'lucide-react';
import { useCart } from '../context/CartContext';
import { useAuth } from '../context/AuthContext';
import { formatVnd } from '../api/client';

export default function CartDrawer() {
  const { items, isOpen, setIsOpen, updateQuantity, removeItem, subtotal, shippingFee } = useCart();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();

  if (!isOpen) return null;

  const handleCheckout = () => {
    setIsOpen(false);
    if (!isAuthenticated) {
      navigate('/login?redirect=/checkout');
    } else {
      navigate('/checkout');
    }
  };

  return (
    <div className="drawer-backdrop" onClick={() => setIsOpen(false)}>
      <aside className="drawer-panel" onClick={(e) => e.stopPropagation()}>
        <div className="drawer-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, fontSize: '1.08rem' }}>
            <ShoppingBag size={20} color="#ea580c" />
            <span>Giỏ hàng của bạn ({items.length} món)</span>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setIsOpen(false)}>
            <X size={18} />
          </button>
        </div>

        <div className="drawer-body">
          {items.length === 0 ? (
            <div style={{ textAlign: 'center', padding: '48px 16px', color: '#64748b' }}>
              <ShoppingBag size={44} style={{ margin: '0 auto 12px', opacity: 0.4 }} />
              <p style={{ fontWeight: 600, marginBottom: 6 }}>Giỏ hàng đang trống</p>
              <p style={{ fontSize: '0.88rem' }}>Hãy chọn món ngon từ thực đơn hoặc nhờ Trợ lý AI tư vấn nhé!</p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              {items.map((item) => (
                <div
                  key={item.productId}
                  style={{
                    display: 'flex',
                    gap: 12,
                    padding: 12,
                    border: '1px solid #e2e8f0',
                    borderRadius: 12,
                    alignItems: 'center'
                  }}
                >
                  <img
                    src={item.imageUrl || 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=200'}
                    alt={item.productName}
                    onError={(e) => {
                      e.currentTarget.src = 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=200';
                    }}
                    style={{ width: 62, height: 62, borderRadius: 10, objectFit: 'cover' }}
                  />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: '0.94rem' }}>{item.productName}</div>
                    <div style={{ color: '#ea580c', fontWeight: 700, fontSize: '0.88rem', margin: '3px 0 8px' }}>
                      {formatVnd(item.price)}
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        style={{ padding: '4px 8px' }}
                        onClick={() => updateQuantity(item.productId, item.quantity - 1)}
                      >
                        <Minus size={14} />
                      </button>
                      <span style={{ fontWeight: 700, minWidth: 22, textAlign: 'center' }}>{item.quantity}</span>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        style={{ padding: '4px 8px' }}
                        onClick={() => updateQuantity(item.productId, item.quantity + 1)}
                      >
                        <Plus size={14} />
                      </button>
                    </div>
                  </div>
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    style={{ padding: '6px 8px' }}
                    onClick={() => removeItem(item.productId)}
                  >
                    <Trash2 size={15} />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {items.length > 0 && (
          <div className="drawer-footer">
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6, fontSize: '0.9rem' }}>
              <span style={{ color: '#64748b' }}>Tạm tính</span>
              <span style={{ fontWeight: 600 }}>{formatVnd(subtotal)}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12, fontSize: '0.9rem' }}>
              <span style={{ color: '#64748b' }}>Phí giao hàng (Miễn phí từ 200k)</span>
              <span style={{ fontWeight: 600 }}>{shippingFee === 0 ? 'Miễn phí' : formatVnd(shippingFee)}</span>
            </div>
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                paddingTop: 10,
                borderTop: '1px solid #e2e8f0',
                marginBottom: 14,
                fontSize: '1.06rem',
                fontWeight: 800
              }}
            >
              <span>Tổng cộng</span>
              <span style={{ color: '#ea580c' }}>{formatVnd(subtotal + shippingFee)}</span>
            </div>
            <button type="button" className="btn btn-primary" style={{ width: '100%' }} onClick={handleCheckout}>
              <span>{isAuthenticated ? 'Tiến hành đặt hàng' : 'Đăng nhập để đặt hàng'}</span>
              <ArrowRight size={17} />
            </button>
          </div>
        )}
      </aside>
    </div>
  );
}
