package com.foodplatform.order.repository;

import com.foodplatform.order.entity.Order;
import com.foodplatform.order.entity.OrderStatus;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class OrderRepository implements PanacheRepository<Order> {

    public Optional<Order> findByOrderCode(String orderCode) {
        return find("orderCode", orderCode).firstResultOptional();
    }

    public PanacheQuery<Order> findByUserId(Long userId, OrderStatus status) {
        if (status != null) {
            return find("userId = ?1 AND status = ?2", Sort.by("createdAt").descending().and("id").descending(), userId, status);
        }
        return find("userId = ?1", Sort.by("createdAt").descending().and("id").descending(), userId);
    }

    public PanacheQuery<Order> findAllFiltered(OrderStatus status, String keyword) {
        StringBuilder query = new StringBuilder("1=1");
        Map<String, Object> params = new HashMap<>();

        if (status != null) {
            query.append(" AND status = :status");
            params.put("status", status);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.append(" AND (LOWER(orderCode) LIKE :kw OR LOWER(customerName) LIKE :kw OR LOWER(customerPhone) LIKE :kw)");
            params.put("kw", "%" + keyword.trim().toLowerCase() + "%");
        }

        return find(query.toString(), Sort.by("createdAt").descending().and("id").descending(), params);
    }

    public List<Order> findPage(PanacheQuery<Order> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }
}
