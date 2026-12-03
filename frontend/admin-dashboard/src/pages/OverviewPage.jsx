import React, { useState, useEffect } from 'react';
import { RefreshCw, Sparkles, Activity } from 'lucide-react';
import { adminRequest, formatVnd } from '../api/client';

export default function OverviewPage() {
  const [stats, setStats] = useState(null);
  const [health, setHealth] = useState(null);
  const [reindexing, setReindexing] = useState(false);
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');

  const loadDashboard = async () => {
    setError('');
    try {
      const [statsRes, healthRes] = await Promise.all([
        adminRequest('/api/orders/stats/summary'),
        adminRequest('/api/gateway/health')
      ]);
      setStats(statsRes);
      setHealth(healthRes);
    } catch (err) {
      setError(err.message);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleReindexAi = async () => {
    setReindexing(true);
    setNotice('');
    setError('');
    try {
      const res = await adminRequest('/api/ai/knowledge/reindex', { method: 'POST' });
      setNotice(
        `Đã đồng bộ tri thức AI thành công: ${res.indexedProducts} món ăn (${res.indexedChunks} chunks) trong ${res.durationMs}ms.`
      );
    } catch (err) {
      setError(err.message);
    } finally {
      setReindexing(false);
    }
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 22, flexWrap: 'wrap', gap: 12 }}>
        <div>
          <h1 style={{ fontSize: '1.55rem', fontWeight: 800 }}>Tổng quan vận hành & Microservices</h1>
          <p style={{ color: '#64748b', fontSize: '0.9rem' }}>
            Theo dõi doanh thu, tình trạng cụm dịch vụ qua API Gateway (8080) và đồng bộ dữ liệu AI RAG
          </p>
        </div>

        <div style={{ display: 'flex', gap: 10 }}>
          <button type="button" className="btn btn-primary" onClick={handleReindexAi} disabled={reindexing}>
            <Sparkles size={16} />
            <span>{reindexing ? 'Đang đồng bộ AI...' : 'Reindex Tri thức AI RAG'}</span>
          </button>
          <button type="button" className="btn btn-secondary" onClick={loadDashboard}>
            <RefreshCw size={16} /> Làm mới
          </button>
        </div>
      </div>

      {notice && <div className="alert alert-success">{notice}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Doanh thu hoàn thành</div>
          <div className="kpi-value" style={{ color: '#16a34a' }}>
            {formatVnd(stats?.completedRevenue || 0)}
          </div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Doanh thu đang xử lý</div>
          <div className="kpi-value" style={{ color: '#2563eb' }}>
            {formatVnd(stats?.activePipelineRevenue || 0)}
          </div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Tổng số đơn hàng</div>
          <div className="kpi-value">{stats?.totalOrders ?? 0}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Trạng thái API Gateway</div>
          <div className="kpi-value" style={{ color: health?.status === 'UP' ? '#16a34a' : '#d97706' }}>
            {health?.status || 'Đang kiểm tra...'}
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 22 }}>
        <div className="card">
          <h3 style={{ fontSize: '1.08rem', fontWeight: 700, marginBottom: 14, display: 'flex', alignItems: 'center', gap: 8 }}>
            <Activity size={18} color="#2563eb" /> Tình trạng 4 Backend Microservices
          </h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Service</th>
                  <th>Endpoint</th>
                  <th>Trạng thái</th>
                  <th>Độ trễ</th>
                </tr>
              </thead>
              <tbody>
                {(health?.services || []).map((svc) => (
                  <tr key={svc.service}>
                    <td style={{ fontWeight: 700 }}>{svc.service}</td>
                    <td style={{ fontSize: '0.84rem', color: '#64748b' }}>{svc.baseUrl}</td>
                    <td>
                      <span className={`badge ${svc.status === 'UP' ? 'badge-up' : 'badge-down'}`}>
                        {svc.status}
                      </span>
                    </td>
                    <td>{svc.latencyMs} ms</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <h3 style={{ fontSize: '1.08rem', fontWeight: 700, marginBottom: 14 }}>Phân bổ đơn hàng theo trạng thái</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Trạng thái</th>
                  <th>Số lượng đơn</th>
                </tr>
              </thead>
              <tbody>
                {Object.entries(stats?.countByStatus || {}).map(([st, count]) => (
                  <tr key={st}>
                    <td>
                      <span className={`badge badge-${st}`}>{st}</span>
                    </td>
                    <td style={{ fontWeight: 700 }}>{count}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
