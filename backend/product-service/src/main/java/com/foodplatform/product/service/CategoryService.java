package com.foodplatform.product.service;

import com.foodplatform.product.dto.CategoryRequest;
import com.foodplatform.product.dto.CategoryResponse;
import com.foodplatform.product.entity.Category;
import com.foodplatform.product.exception.ApiException;
import com.foodplatform.product.repository.CategoryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class CategoryService {

    private static final Logger LOG = Logger.getLogger(CategoryService.class);

    @Inject
    CategoryRepository categoryRepository;

    public List<CategoryResponse> getAllCategories(boolean includeInactive) {
        return categoryRepository.listAllOrdered(includeInactive).stream()
                .map(CategoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy danh mục id=" + id));
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String trimmedName = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ApiException(Response.Status.CONFLICT, "Tên danh mục đã tồn tại: " + trimmedName);
        }

        Category category = new Category();
        category.setName(trimmedName);
        category.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        category.setActive(request.getActive() != null ? request.getActive() : true);

        categoryRepository.persist(category);
        LOG.infof("Created category id=%d name=%s", category.getId(), category.getName());
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy danh mục id=" + id));

        String trimmedName = request.getName().trim();
        categoryRepository.findByNameIgnoreCase(trimmedName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(Response.Status.CONFLICT, "Tên danh mục đã tồn tại: " + trimmedName);
            }
        });

        category.setName(trimmedName);
        category.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        if (request.getActive() != null) {
            category.setActive(request.getActive());
        }

        categoryRepository.persist(category);
        LOG.infof("Updated category id=%d name=%s", category.getId(), category.getName());
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy danh mục id=" + id));
        category.setActive(false);
        categoryRepository.persist(category);
        LOG.infof("Soft-deactivated category id=%d", id);
    }
}
