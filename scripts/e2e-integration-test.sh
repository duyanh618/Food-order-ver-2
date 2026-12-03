#!/usr/bin/env bash
set -euo pipefail

GATEWAY="http://localhost:8080"

echo "=========================================================="
echo " KIỂM THỬ TỔNG THỂ END-TO-END QUA API GATEWAY (:8080)"
echo "=========================================================="

echo "[1/7] Kiểm tra Aggregated Health Check (/api/gateway/health)..."
HEALTH_JSON=$(curl -fsS "$GATEWAY/api/gateway/health")
echo "$HEALTH_JSON" | python3 -c "
import sys, json
data = json.load(sys.stdin)
assert data['status'] == 'UP', f'Gateway not UP: {data}'
print('  -> Gateway status:', data['status'], '| Services:', [s['service']+':'+s['status'] for s in data['services']])
"

echo "[2/7] Đăng nhập tài khoản Admin & Customer qua /api/auth/login..."
ADMIN_TOKEN=$(curl -fsS -X POST "$GATEWAY/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@foodplatform.local","password":"Admin@123"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")

CUSTOMER_TOKEN=$(curl -fsS -X POST "$GATEWAY/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"customer@foodplatform.local","password":"Customer@123"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")

echo "  -> Đã lấy JWT cho Admin và Customer thành công."

echo "[3/7] Lấy danh sách danh mục & món ăn công khai (/api/categories, /api/products)..."
FIRST_PRODUCT_ID=$(curl -fsS "$GATEWAY/api/products?page=0&size=5" \
  | python3 -c "import sys,json; items=json.load(sys.stdin)['items']; assert len(items)>0; print(items[0]['id'])")
echo "  -> Tìm thấy sản phẩm mẫu ID = $FIRST_PRODUCT_ID"

echo "[4/7] Admin kích hoạt Reindex tri thức AI RAG (/api/ai/knowledge/reindex)..."
curl -fsS -X POST "$GATEWAY/api/ai/knowledge/reindex" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  | python3 -c "import sys,json; d=json.load(sys.stdin); print('  -> Indexed products:', d['totalProductsFetched'], 'chunks:', d['totalChunksIndexed'])"

echo "[5/7] Khách hàng hỏi AI Chatbot tư vấn món ăn (/api/ai/chat)..."
curl -fsS -X POST "$GATEWAY/api/ai/chat" \
  -H "Content-Type: application/json" \
  -d '{"message":"Gợi ý cho mình món ăn ngon dưới 100k","maxPrice":100000}' \
  | python3 -c "import sys,json; d=json.load(sys.stdin); assert d['grounded'] is True; print('  -> AI Grounded:', d['grounded'], '| Sources:', len(d['sources']))"

echo "[6/7] Khách hàng đặt đơn hàng mới (/api/orders)..."
ORDER_PAYLOAD=$(printf '{"customerName":"Nguyen Van Khach","customerPhone":"0900000003","deliveryAddress":"789 Customer Road, District 7, HCMC","paymentMethod":"COD","note":"E2E Automated Order","items":[{"productId":%s,"quantity":2}]}' "$FIRST_PRODUCT_ID")

ORDER_JSON=$(curl -fsS -X POST "$GATEWAY/api/orders" \
  -H "Authorization: Bearer $CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d "$ORDER_PAYLOAD")

ORDER_ID=$(echo "$ORDER_JSON" | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")
ORDER_CODE=$(echo "$ORDER_JSON" | python3 -c "import sys,json; print(json.load(sys.stdin)['orderCode'])")
echo "  -> Đã tạo đơn hàng ID=$ORDER_ID, Code=$ORDER_CODE"

echo "[7/7] Admin xác nhận & hoàn thành đơn hàng, kiểm tra thống kê doanh thu..."
curl -fsS -X PATCH "$GATEWAY/api/orders/$ORDER_ID/status" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED"}' >/dev/null

curl -fsS "$GATEWAY/api/orders/stats/summary" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  | python3 -c "import sys,json; s=json.load(sys.stdin); print('  -> Total Orders:', s['totalOrders'], '| Completed Revenue:', s['completedRevenue'])"

echo ""
echo "=========================================================="
echo " TẤT CẢ 7 BƯỚC KIỂM THỬ END-TO-END ĐÃ PASS 100%!"
echo "=========================================================="

