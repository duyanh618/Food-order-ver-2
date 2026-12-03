package com.foodplatform.product.repository;

import com.foodplatform.product.entity.Category;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CategoryRepository implements PanacheRepository<Category> {

    public List<Category> listAllOrdered(boolean includeInactive) {
        if (includeInactive) {
            return listAll(Sort.by("id").ascending());
        }
        return list("active = true", Sort.by("id").ascending());
    }

    public Optional<Category> findByNameIgnoreCase(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return find("LOWER(name) = ?1", name.trim().toLowerCase()).firstResultOptional();
    }

    public boolean existsByNameIgnoreCase(String name) {
        if (name == null) {
            return false;
        }
        return count("LOWER(name) = ?1", name.trim().toLowerCase()) > 0;
    }
}
