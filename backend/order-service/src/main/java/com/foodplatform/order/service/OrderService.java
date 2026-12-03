package com.foodplatform.order.service;

import com.foodplatform.order.client.ProductClient;
import com.foodplatform.order.client.ProductSummaryDto;
import com.foodplatform.order.dto.*;
import com.foodplatform.order.entity.*;
import com.foodplatform.order.exception.ApiException;
import com.foodplatform.order.repository.OrderRepository;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class OrderService {

    private static final Logger LOG = Logger.getLogger(OrderService.class);

    @Inject
    OrderRepository orderRepository;

    @Inject
    @RestClient
    ProductClient productClient;

    @ConfigProperty(name = "app.order.free-shipping-threshold", defaultValue = "150000")
    BigDecimal freeShippingThreshold;

    @ConfigProperty(name = "app.order.default-shipping-fee", defaultValue = "15000")
    BigDecimal defaultShippingFee;

    @Transactional
    public OrderResponse createOrder(Long userId, String customerEmail, CreateOrderRequest request) {
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (CreateOrderItemRequest itemReq : request.getItems()) {
            mergedQuantities.merge(itemReq.getProductId(), itemReq.getQuantity(), Integer::sum);
        }

        Order order = new Order();
        order.setOrderCode(generateOrderCode());
        order.setUserId(userId);
        order.setCustomerEmail(customerEmail != null ? customerEmail : "unknown@foodplatform.local");
        order.setCustomerName(request.getCustomerName().trim());
        order.setCustomerPhone(request.getCustomerPhone().trim());
        order.setDeliveryAddress(request.getDeliveryAddress().trim());
        order.setNote(request.getNote() != null ? request.getNote().trim() : null);
        order.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : PaymentMethod.COD);
        order.setPaymentStatus(PaymentStatus.UNPAID);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();

            ProductSummaryDto product = fetchAndValidateProduct(productId);

            BigDecimal unitPrice = product.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            OrderItem item = new OrderItem();
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setProductImageUrl(product.getImageUrl());
            item.setUnitPrice(unitPrice);
            item.setQuantity(qty);
            item.setLineTotal(lineTotal);
            order.addItem(item);
        }

        BigDecimal shippingFee = (subtotal.compareTo(freeShippingThreshold) >= 0
                ? BigDecimal.ZERO
                : defaultShippingFee).setScale(2, RoundingMode.HALF_UP);

        order.setSubtotalAmount(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(subtotal.add(shippingFee).setScale(2, RoundingMode.HALF_UP));

        orderRepository.persist(order);
        LOG.infof("Created order code=%s id=%d userId=%d total=%s",
                order.getOrderCode(), order.getId(), userId, order.getTotalAmount());
        return OrderResponse.fromEntity(order);
    }

    private ProductSummaryDto fetchAndValidateProduct(Long productId) {
        try {
            ProductSummaryDto product = productClient.getProductById(productId);
            if (product == null || product.getId() == null) {
                throw new ApiException(Response.Status.BAD_REQUEST, "Không tìm thấy sản phẩm id=" + productId);
            }
            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new ApiException(Response.Status.BAD_REQUEST,
                        "Món ăn '" + product.getName() + "' hiện đã ngừng phục vụ");
            }
            if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ApiException(Response.Status.BAD_REQUEST,
                        "Giá sản phẩm không hợp lệ cho id=" + productId);
            }
            return product;
        } catch (ApiException e) {
            throw e;
        } catch (WebApplicationException wae) {
            if (wae.getResponse() != null && wae.getResponse().getStatus() == 404) {
                throw new ApiException(Response.Status.BAD_REQUEST, "Không tìm thấy sản phẩm id=" + productId);
            }
            LOG.errorf(wae, "Error calling product-service for productId=%d", productId);
            throw new ApiException(Response.Status.BAD_GATEWAY, "Không thể xác thực thông tin món ăn từ Product Service");
        } catch (ProcessingException pe) {
            LOG.errorf(pe, "Product service unreachable when validating productId=%d", productId);
            throw new ApiException(Response.Status.SERVICE_UNAVAILABLE, "Dịch vụ món ăn (Product Service) tạm thời không khả dụng");
        }
    }

    public PageResponse<OrderResponse> getMyOrders(Long userId, OrderStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        PanacheQuery<Order> query = orderRepository.findByUserId(userId, status);
        long total = query.count();
        List<OrderResponse> items = orderRepository.findPage(query, safePage, safeSize).stream()
                .map(OrderResponse::fromEntity)
                .collect(Collectors.toList());

        return new PageResponse<>(items, safePage, safeSize, total);
    }

    public PageResponse<OrderResponse> listAllOrders(OrderStatus status, String keyword, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        PanacheQuery<Order> query = orderRepository.findAllFiltered(status, keyword);
        long total = query.count();
        List<OrderResponse> items = orderRepository.findPage(query, safePage, safeSize).stream()
                .map(OrderResponse::fromEntity)
                .collect(Collectors.toList());

        return new PageResponse<>(items, safePage, safeSize, total);
    }

    public OrderResponse getOrderById(Long orderId, Long requesterUserId, boolean isStaff) {
        Order order = orderRepository.findByIdOptional(orderId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy đơn hàng id=" + orderId));

        if (!isStaff && !order.getUserId().equals(requesterUserId)) {
            throw new ApiException(Response.Status.FORBIDDEN, "Bạn không có quyền xem đơn hàng này");
        }
        return OrderResponse.fromEntity(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long requesterUserId, boolean isStaff, String reason) {
        Order order = orderRepository.findByIdOptional(orderId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy đơn hàng id=" + orderId));

        if (!isStaff && !order.getUserId().equals(requesterUserId)) {
            throw new ApiException(Response.Status.FORBIDDEN, "Bạn không có quyền hủy đơn hàng này");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(Response.Status.BAD_REQUEST, "Đơn hàng đã được hủy trước đó");
        }
        if (order.getStatus() == OrderStatus.COMPLETED) {
            throw new ApiException(Response.Status.BAD_REQUEST, "Không thể hủy đơn hàng đã hoàn thành");
        }
        if (!isStaff && order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new ApiException(Response.Status.BAD_REQUEST,
                    "Chỉ có thể hủy đơn khi đang chờ xác nhận hoặc mới xác nhận (trạng thái hiện tại: " + order.getStatus() + ")");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason != null && !reason.isBlank()
                ? reason.trim()
                : (isStaff ? "Cửa hàng hủy đơn" : "Khách hàng yêu cầu hủy đơn"));
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        orderRepository.persist(order);
        LOG.infof("Cancelled order id=%d code=%s by userId=%d (isStaff=%b)", order.getId(), order.getOrderCode(), requesterUserId, isStaff);
        return OrderResponse.fromEntity(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = orderRepository.findByIdOptional(orderId)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy đơn hàng id=" + orderId));

        OrderStatus current = order.getStatus();
        OrderStatus next = request.getStatus();

        if (current == OrderStatus.COMPLETED && next != OrderStatus.COMPLETED) {
            throw new ApiException(Response.Status.BAD_REQUEST, "Đơn hàng đã hoàn thành, không thể đổi sang trạng thái khác");
        }
        if (current == OrderStatus.CANCELLED && next != OrderStatus.CANCELLED) {
            throw new ApiException(Response.Status.BAD_REQUEST, "Đơn hàng đã hủy, không thể khôi phục trạng thái");
        }

        order.setStatus(next);

        if (next == OrderStatus.CANCELLED) {
            order.setCancelReason(request.getCancelReason() != null && !request.getCancelReason().isBlank()
                    ? request.getCancelReason().trim()
                    : "Quản lý hủy đơn hàng");
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
        } else if (request.getPaymentStatus() != null) {
            order.setPaymentStatus(request.getPaymentStatus());
        } else if (next == OrderStatus.COMPLETED && order.getPaymentStatus() == PaymentStatus.UNPAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        orderRepository.persist(order);
        LOG.infof("Updated order id=%d status %s -> %s", order.getId(), current, next);
        return OrderResponse.fromEntity(order);
    }

    public OrderStatsSummary getOrderStatsSummary() {
        List<Order> allOrders = orderRepository.listAll();
        Map<String, Long> countByStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            countByStatus.put(s.name(), 0L);
        }

        BigDecimal completedRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal activePipelineRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Order o : allOrders) {
            countByStatus.merge(o.getStatus().name(), 1L, Long::sum);
            if (o.getStatus() == OrderStatus.COMPLETED) {
                completedRevenue = completedRevenue.add(o.getTotalAmount());
            } else if (o.getStatus() != OrderStatus.CANCELLED) {
                activePipelineRevenue = activePipelineRevenue.add(o.getTotalAmount());
            }
        }

        OrderStatsSummary summary = new OrderStatsSummary();
        summary.setTotalOrders(allOrders.size());
        summary.setCompletedRevenue(completedRevenue.setScale(2, RoundingMode.HALF_UP));
        summary.setActivePipelineRevenue(activePipelineRevenue.setScale(2, RoundingMode.HALF_UP));
        summary.setCountByStatus(countByStatus);
        return summary;
    }

    private String generateOrderCode() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + datePart + "-" + randomPart;
    }
}
