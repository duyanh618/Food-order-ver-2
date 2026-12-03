package com.foodplatform.product.repository;

import com.foodplatform.product.entity.Product;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class ProductRepository implements PanacheRepository<Product> {

    public PanacheQuery<Product> findFiltered(Long categoryId, Boolean featured, boolean includeInactive) {
        StringBuilder query = new StringBuilder("1=1");
        Map<String, Object> params = new HashMap<>();

        if (!includeInactive) {
            query.append(" AND active = true");
        }
        if (categoryId != null) {
            query.append(" AND categoryId = :categoryId");
            params.put("categoryId", categoryId);
        }
        if (featured != null) {
            query.append(" AND featured = :featured");
            params.put("featured", featured);
        }

        return find(query.toString(), Sort.by("featured").descending().and("id").descending(), params);
    }

    public PanacheQuery<Product> searchByName(String keyword, boolean includeInactive) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim().toLowerCase()) + "%";
        if (includeInactive) {
            return find("LOWER(name) LIKE ?1", Sort.by("featured").descending().and("id").descending(), pattern);
        }
        return find("active = true AND LOWER(name) LIKE ?1", Sort.by("featured").descending().and("id").descending(), pattern);
    }

    public List<Product> findPage(PanacheQuery<Product> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }

    public List<Product> listAllActive() {
        return list("active = true", Sort.by("categoryId").ascending().and("id").ascending());
    }
}
