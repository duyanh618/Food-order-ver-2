import React, { useState, useRef, useEffect } from 'react';
import { Bot, X, Send, Sparkles, Plus } from 'lucide-react';
import { apiRequest, formatVnd } from '../api/client';
import { useCart } from '../context/CartContext';

const QUICK_PROMPTS = [
  'Gợi ý món ăn ngon dưới 80k',
  'Món nào đang nổi bật tại quán?',
  'Tư vấn combo bữa tối cho 2 người'
];

export default function AiChatWidget() {
  const [open, setOpen] = useState(false);
  const [sessionId, setSessionId] = useState(() => localStorage.getItem('ai_chat_session_id') || '');
  const [input, setInput] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [loading, setLoading] = useState(false);
  const [messages, setMessages] = useState([
    {
      id: 'welcome',
      role: 'assistant',
      content:
        'Xin chào! Mình là Trợ lý Ẩm thực AI (RAG). Bạn muốn tìm món cay, món thanh đạm hay lọc theo ngân sách bao nhiêu?'
    }
  ]);
  const { addItem, setIsOpen: openCart } = useCart();
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, open]);

  const sendMessage = async (textToSend) => {
    const query = (textToSend ?? input).trim();
    if (!query || loading) return;

    const userMsg = { id: Date.now().toString(), role: 'user', content: query };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setLoading(true);

    try {
      const payload = { message: query };
      if (sessionId) payload.sessionId = sessionId;
      if (maxPrice && Number(maxPrice) > 0) payload.maxPrice = Number(maxPrice);

      const res = await apiRequest('/api/ai/chat', {
        method: 'POST',
        body: JSON.stringify(payload)
      });

      if (res.sessionId) {
        setSessionId(res.sessionId);
        localStorage.setItem('ai_chat_session_id', res.sessionId);
      }

      setMessages((prev) => [
        ...prev,
        {
          id: `${Date.now()}-ai`,
          role: 'assistant',
          content: res.answer,
          sources: res.sources || [],
          providerMode: res.providerMode
        }
      ]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: `${Date.now()}-err`,
          role: 'assistant',
          content: `Xin lỗi, hiện chưa thể kết nối trợ lý AI: ${err.message}`
        }
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <button type="button" className="ai-fab" onClick={() => setOpen((o) => !o)}>
        <Bot size={20} />
        <span>Hỏi Trợ Lý AI</span>
      </button>

      {open && (
        <div className="ai-window">
          <div className="ai-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Sparkles size={18} color="#fdba74" />
              <div>
                <div style={{ fontWeight: 700, fontSize: '0.94rem' }}>AI Menu Concierge</div>
                <div style={{ fontSize: '0.73rem', color: '#94a3b8' }}>Tìm kiếm ngữ nghĩa RAG theo thực đơn</div>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setOpen(false)}
              style={{ background: 'transparent', border: 'none', color: 'white', cursor: 'pointer' }}
            >
              <X size={18} />
            </button>
          </div>

          <div
            style={{
              padding: '8px 12px',
              background: '#fff7ed',
              borderBottom: '1px solid #fed7aa',
              display: 'flex',
              alignItems: 'center',
              gap: 8,
              fontSize: '0.82rem'
            }}
          >
            <span style={{ fontWeight: 600, color: '#9a3412' }}>Ngân sách tối đa:</span>
            <select
              value={maxPrice}
              onChange={(e) => setMaxPrice(e.target.value)}
              style={{
                padding: '3px 8px',
                borderRadius: 8,
                border: '1px solid #fdba74',
                background: 'white',
                fontSize: '0.8rem'
              }}
            >
              <option value="">Không giới hạn</option>
              <option value="50000">Dưới 50.000đ</option>
              <option value="80000">Dưới 80.000đ</option>
              <option value="120000">Dưới 120.000đ</option>
              <option value="200000">Dưới 200.000đ</option>
            </select>
          </div>

          <div className="ai-messages">
            {messages.map((m) => (
              <div key={m.id} className={`msg-bubble ${m.role === 'user' ? 'msg-user' : 'msg-assistant'}`}>
                <div>{m.content}</div>
                {m.sources && m.sources.length > 0 && (
                  <div style={{ marginTop: 8 }}>
                    <div style={{ fontSize: '0.74rem', fontWeight: 700, color: '#9a3412', marginBottom: 4 }}>
                      Món gợi ý từ thực đơn:
                    </div>
                    {m.sources.map((src) => (
                      <div key={src.productId} className="ai-source-card">
                        <div>
                          <div style={{ fontWeight: 700 }}>{src.productName}</div>
                          <div style={{ color: '#ea580c', fontWeight: 600 }}>{formatVnd(src.price)}</div>
                        </div>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          style={{ padding: '4px 9px' }}
                          onClick={() => {
                            addItem(src, 1);
                            openCart(true);
                          }}
                        >
                          <Plus size={14} /> Thêm
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
            {loading && (
              <div className="msg-bubble msg-assistant" style={{ color: '#64748b' }}>
                Đang tra cứu thực đơn phù hợp...
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          <div style={{ padding: '6px 10px', display: 'flex', gap: 6, overflowX: 'auto', borderTop: '1px solid #f1f5f9' }}>
            {QUICK_PROMPTS.map((q) => (
              <button
                key={q}
                type="button"
                onClick={() => sendMessage(q)}
                style={{
                  fontSize: '0.74rem',
                  padding: '4px 9px',
                  borderRadius: 999,
                  border: '1px solid #e2e8f0',
                  background: '#f8fafc',
                  whiteSpace: 'nowrap',
                  cursor: 'pointer'
                }}
              >
                {q}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage();
            }}
            style={{
              display: 'flex',
              padding: 10,
              gap: 8,
              borderTop: '1px solid #e2e8f0',
              background: 'white'
            }}
          >
            <input
              type="text"
              className="form-control"
              placeholder="Nhập câu hỏi về món ăn..."
              value={input}
              onChange={(e) => setInput(e.target.value)}
            />
            <button type="submit" className="btn btn-primary" disabled={loading || !input.trim()}>
              <Send size={16} />
            </button>
          </form>
        </div>
      )}
    </>
  );
}
