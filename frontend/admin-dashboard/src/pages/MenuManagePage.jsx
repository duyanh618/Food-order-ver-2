import React, { useState, useEffect } from 'react';
import { Plus, Edit2, Trash2 } from 'lucide-react';
import { adminRequest, formatVnd } from '../api/client';

export default function MenuManagePage() {
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [error, setError] = useState('');

  // Product modal state
  const [showProdModal, setShowProdModal] = useState(false);
  const [editingProduct, setEditingProduct] = useState(null);
  const [prodForm, setProdForm] = useState({
    categoryId: '',
    name: '',
    description: '',
    price: '',
    imageUrl: '',
    active: true,
    featured: false
  });

  // Category modal state
  const [showCatModal, setShowCatModal] = useState(false);
  const [catForm, setCatForm] = useState({ name: '', description: '', active: true });

  const loadAll = async () => {
    setError('');
    try {
      const [cats, prods] = await Promise.all([
        adminRequest('/api/categories?includeInactive=true'),
        adminRequest('/api/products?includeInactive=true&page=0&size=50')
      ]);
      setCategories(cats || []);
      setProducts(prods?.items || []);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const openCreateProduct = () => {
    setEditingProduct(null);
    setProdForm({
      categoryId: categories[0]?.id || '',
      name: '',
      description: '',
      price: '',
      imageUrl: '',
      active: true,
      featured: false
    });
    setShowProdModal(true);
  };

  const openEditProduct = (p) => {
    setEditingProduct(p);
    setProdForm({
      categoryId: p.categoryId,
      name: p.name,
      description: p.description || '',
      price: p.price,
      imageUrl: p.imageUrl || '',
      active: Boolean(p.active),
      featured: Boolean(p.featured)
    });
    setShowProdModal(true);
  };

  const saveProduct = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...prodForm,
        categoryId: Number(prodForm.categoryId),
        price: Number(prodForm.price)
      };
      if (editingProduct) {
        await adminRequest(`/api/products/${editingProduct.id}`, {
          method: 'PUT',
          body: JSON.stringify(payload)
        });
      } else {
        await adminRequest('/api/products', {
          method: 'POST',
          body: JSON.stringify(payload)
        });
      }
      setShowProdModal(false);
      loadAll();
    } catch (err) {
      alert(err.message);
    }
  };

  const deleteProduct = async (id) => {
    if (!window.confirm('Xóa món ăn này khỏi thực đơn?')) return;
    try {
      await adminRequest(`/api/products/${id}`, { method: 'DELETE' });
      loadAll();
    } catch (err) {
      alert(err.message);
    }
  };

  const saveCategory = async (e) => {
    e.preventDefault();
    try {
      await adminRequest('/api/categories', {
        method: 'POST',
        body: JSON.stringify(catForm)
      });
      setShowCatModal(false);
      setCatForm({ name: '', description: '', active: true });
      loadAll();
    } catch (err) {
      alert(err.message);
    }
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.55rem', fontWeight: 800 }}>Quản lý Thực đơn & Danh mục</h1>
        <div style={{ display: 'flex', gap: 10 }}>
          <button type="button" className="btn btn-secondary" onClick={() => setShowCatModal(true)}>
            <Plus size={16} /> Thêm danh mục
          </button>
          <button type="button" className="btn btn-primary" onClick={openCreateProduct}>
            <Plus size={16} /> Thêm món mới
          </button>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card" style={{ marginBottom: 22 }}>
        <h3 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: 12 }}>
          Danh mục hiện có ({categories.length})
        </h3>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          {categories.map((c) => (
            <span
              key={c.id}
              style={{
                padding: '6px 14px',
                borderRadius: 999,
                background: '#f8fafc',
                border: '1px solid #e2e8f0',
                fontSize: '0.88rem',
                fontWeight: 600
              }}
            >
              #{c.id} • {c.name}
            </span>
          ))}
        </div>
      </div>

      <div className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Tên món</th>
                <th>Danh mục</th>
                <th>Giá bán</th>
                <th>Nổi bật</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {products.map((p) => (
                <tr key={p.id}>
                  <td>#{p.id}</td>
                  <td>
                    <div style={{ fontWeight: 700 }}>{p.name}</div>
                    <div style={{ fontSize: '0.82rem', color: '#64748b' }}>{p.description}</div>
                  </td>
                  <td>{p.categoryName}</td>
                  <td style={{ fontWeight: 700 }}>{formatVnd(p.price)}</td>
                  <td>{p.featured ? '★ Có' : '—'}</td>
                  <td>
                    <span className={`badge ${p.active ? 'badge-up' : 'badge-down'}`}>
                      {p.active ? 'Đang bán' : 'Tạm ngưng'}
                    </span>
                  </td>
                  <td>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEditProduct(p)}>
                        <Edit2 size={14} />
                      </button>
                      <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteProduct(p.id)}>
                        <Trash2 size={14} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {showProdModal && (
        <div className="modal-backdrop" onClick={() => setShowProdModal(false)}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ fontWeight: 800, marginBottom: 16 }}>
              {editingProduct ? 'Cập nhật món ăn' : 'Thêm món ăn mới'}
            </h3>
            <form onSubmit={saveProduct}>
              <div className="form-group">
                <label className="form-label">Danh mục *</label>
                <select
                  className="form-control"
                  required
                  value={prodForm.categoryId}
                  onChange={(e) => setProdForm({ ...prodForm, categoryId: e.target.value })}
                >
                  <option value="">-- Chọn danh mục --</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-group">
                <label className="form-label">Tên món ăn *</label>
                <input
                  type="text"
                  className="form-control"
                  required
                  value={prodForm.name}
                  onChange={(e) => setProdForm({ ...prodForm, name: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Mô tả hương vị / nguyên liệu</label>
                <textarea
                  className="form-control"
                  rows={2}
                  value={prodForm.description}
                  onChange={(e) => setProdForm({ ...prodForm, description: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Giá bán (VND) *</label>
                <input
                  type="number"
                  className="form-control"
                  required
                  min={1000}
                  step={500}
                  value={prodForm.price}
                  onChange={(e) => setProdForm({ ...prodForm, price: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">URL hình ảnh</label>
                <input
                  type="text"
                  className="form-control"
                  value={prodForm.imageUrl}
                  onChange={(e) => setProdForm({ ...prodForm, imageUrl: e.target.value })}
                  placeholder="https://..."
                />
              </div>
              <div style={{ display: 'flex', gap: 18, marginBottom: 18 }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.9rem' }}>
                  <input
                    type="checkbox"
                    checked={prodForm.featured}
                    onChange={(e) => setProdForm({ ...prodForm, featured: e.target.checked })}
                  />
                  Món nổi bật
                </label>
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.9rem' }}>
                  <input
                    type="checkbox"
                    checked={prodForm.active}
                    onChange={(e) => setProdForm({ ...prodForm, active: e.target.checked })}
                  />
                  Đang mở bán
                </label>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setShowProdModal(false)}>
                  Hủy
                </button>
                <button type="submit" className="btn btn-primary">
                  Lưu món ăn
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {showCatModal && (
        <div className="modal-backdrop" onClick={() => setShowCatModal(false)}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ fontWeight: 800, marginBottom: 16 }}>Thêm danh mục mới</h3>
            <form onSubmit={saveCategory}>
              <div className="form-group">
                <label className="form-label">Tên danh mục *</label>
                <input
                  type="text"
                  className="form-control"
                  required
                  value={catForm.name}
                  onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
                />
              </div>
              <div className="form-group">
                <label className="form-label">Mô tả</label>
                <input
                  type="text"
                  className="form-control"
                  value={catForm.description}
                  onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setShowCatModal(false)}>
                  Hủy
                </button>
                <button type="submit" className="btn btn-primary">
                  Tạo danh mục
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
