import React, { useState, useEffect } from 'react';
import { Search, Sparkles, Plus, Check } from 'lucide-react';
import { apiRequest, formatVnd } from '../api/client';
import { useCart } from '../context/CartContext';

const FALLBACK_IMG = 'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=600';

export default function MenuPage() {
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [featuredOnly, setFeaturedOnly] = useState(false);
  const [searchTerm, setSearchTerm] = useState('');
  const [activeSearch, setActiveSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [justAddedId, setJustAddedId] = useState(null);

  const { addItem } = useCart();

  useEffect(() => {
    apiRequest('/api/categories')
      .then((data) => setCategories(Array.isArray(data) ? data : []))
      .catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');

    let url = `/api/products?page=${page}&size=12`;
    if (activeSearch.trim()) {
      url = `/api/products/search?name=${encodeURIComponent(activeSearch.trim())}&page=${page}&size=12`;
    } else {
      if (selectedCategory) url += `&categoryId=${selectedCategory}`;
      if (featuredOnly) url += `&featured=true`;
    }

    apiRequest(url)
      .then((res) => {
        if (cancelled) return;
        setProducts(res?.items || []);
        setTotalPages(res?.totalPages || 0);
      })
      .catch((err) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [selectedCategory, featuredOnly, activeSearch, page]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setSelectedCategory(null);
    setFeaturedOnly(false);
    setPage(0);
    setActiveSearch(searchTerm);
  };

  const handleAdd = (product) => {
    addItem(product, 1);
    setJustAddedId(product.id);
    setTimeout(() => setJustAddedId(null), 900);
  };

  return (
    <div>
      <section className="hero">
        <div className="container hero-grid">
          <div>
            <div className="hero-tag">
              <Sparkles size={15} />
              <span>Giao nóng trong 30 phút • Tư vấn thực đơn AI RAG</span>
            </div>
            <h1>Hương vị Việt chuẩn vị, đặt món chỉ trong vài chạm</h1>
            <p>
              Khám phá thực đơn phong phú từ phở, bún, cơm tấm đến đồ uống giải nhiệt.
              Cần gợi ý theo khẩu vị hoặc ngân sách? Mở ngay Trợ lý AI ở góc màn hình!
            </p>
            <form className="search-bar" onSubmit={handleSearchSubmit}>
              <input
                type="text"
                placeholder="Tìm món ăn (ví dụ: Bún bò, Cơm tấm, Trà đào...)"
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
              />
              <button type="submit" className="btn btn-primary">
                <Search size={17} />
                <span>Tìm kiếm</span>
              </button>
            </form>
          </div>

          <div className="hero-card">
            <div style={{ fontWeight: 700, fontSize: '1.05rem', marginBottom: 10 }}>
              Ưu đãi & Tiện ích hệ thống
            </div>
            <ul style={{ listStyle: 'none', display: 'flex', flexDirection: 'column', gap: 8, fontSize: '0.9rem', color: '#e2e8f0' }}>
              <li>✓ Miễn phí giao hàng cho đơn từ 200.000 ₫</li>
              <li>✓ Theo dõi trạng thái đơn hàng theo thời gian thực</li>
              <li>✓ Thanh toán linh hoạt COD, Chuyển khoản, Ví điện tử</li>
              <li>✓ Trợ lý AI tư vấn món ăn dựa trên dữ liệu thực đơn thật</li>
            </ul>
          </div>
        </div>
      </section>

      <main className="container">
        <div className="category-strip">
          <button
            type="button"
            className={`pill ${!selectedCategory && !featuredOnly && !activeSearch ? 'active' : ''}`}
            onClick={() => {
              setSelectedCategory(null);
              setFeaturedOnly(false);
              setActiveSearch('');
              setSearchTerm('');
              setPage(0);
            }}
          >
            Tất cả món
          </button>

          <button
            type="button"
            className={`pill ${featuredOnly ? 'active' : ''}`}
            onClick={() => {
              setFeaturedOnly((v) => !v);
              setSelectedCategory(null);
              setActiveSearch('');
              setPage(0);
            }}
          >
            ★ Món nổi bật
          </button>

          {categories.map((cat) => (
            <button
              key={cat.id}
              type="button"
              className={`pill ${selectedCategory === cat.id ? 'active' : ''}`}
              onClick={() => {
                setSelectedCategory(cat.id);
                setFeaturedOnly(false);
                setActiveSearch('');
                setPage(0);
              }}
            >
              {cat.name}
            </button>
          ))}
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        {loading ? (
          <div style={{ textAlign: 'center', padding: '48px 0', color: '#64748b' }}>
            Đang tải danh sách món ăn...
          </div>
        ) : products.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: 48, marginBottom: 32 }}>
            <p style={{ fontWeight: 700, fontSize: '1.1rem', marginBottom: 6 }}>Không tìm thấy món ăn phù hợp</p>
            <p style={{ color: '#64748b' }}>Hãy thử từ khóa khác hoặc chọn lại danh mục phía trên.</p>
          </div>
        ) : (
          <>
            <div className="product-grid">
              {products.map((product) => (
                <article key={product.id} className="product-card">
                  <div className="product-img-wrap">
                    <img
                      src={product.imageUrl || FALLBACK_IMG}
                      alt={product.name}
                      onError={(e) => {
                        e.currentTarget.src = FALLBACK_IMG;
                      }}
                    />
                    {product.featured && <span className="badge-featured">Nổi bật</span>}
                  </div>
                  <div className="product-body">
                    <div className="product-cat">{product.categoryName || 'Thực đơn'}</div>
                    <h3 className="product-title">{product.name}</h3>
                    <p className="product-desc">{product.description || 'Hương vị thơm ngon, chế biến tươi mới mỗi ngày.'}</p>
                    <div className="product-footer">
                      <span className="product-price">{formatVnd(product.price)}</span>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => handleAdd(product)}
                      >
                        {justAddedId === product.id ? (
                          <>
                            <Check size={15} /> Đã thêm
                          </>
                        ) : (
                          <>
                            <Plus size={15} /> Thêm giỏ
                          </>
                        )}
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </div>

            {totalPages > 1 && (
              <div style={{ display: 'flex', justifyContent: 'center', gap: 10, marginBottom: 40 }}>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Trang trước
                </button>
                <span style={{ display: 'inline-flex', alignItems: 'center', fontWeight: 600, fontSize: '0.9rem' }}>
                  Trang {page + 1} / {totalPages}
                </span>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={page + 1 >= totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Trang sau
                </button>
              </div>
            )}
          </>
        )}
      </main>
    </div>
  );
}
