package com.foodplatform.product.service;

import com.foodplatform.product.dto.PageResponse;
import com.foodplatform.product.dto.ProductKnowledgeItem;
import com.foodplatform.product.dto.ProductRequest;
import com.foodplatform.product.dto.ProductResponse;
import com.foodplatform.product.entity.Category;
import com.foodplatform.product.entity.Product;
import com.foodplatform.product.exception.ApiException;
import com.foodplatform.product.repository.CategoryRepository;
import com.foodplatform.product.repository.ProductRepository;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class ProductService {

    private static final Logger LOG = Logger.getLogger(ProductService.class);

    @Inject
    ProductRepository productRepository;

    @Inject
    CategoryRepository categoryRepository;

    private Map<Long, String> buildCategoryNameMap() {
        return categoryRepository.listAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
    }

    public PageResponse<ProductResponse> listProducts(Long categoryId, Boolean featured, boolean includeInactive, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        PanacheQuery<Product> query = productRepository.findFiltered(categoryId, featured, includeInactive);
        long total = query.count();
        List<Product> products = productRepository.findPage(query, safePage, safeSize);
        Map<Long, String> categoryMap = buildCategoryNameMap();

        List<ProductResponse> items = products.stream()
                .map(p -> ProductResponse.fromEntity(p, categoryMap.getOrDefault(p.getCategoryId(), "Khác")))
                .collect(Collectors.toList());

        return new PageResponse<>(items, safePage, safeSize, total);
    }

    public PageResponse<ProductResponse> searchProducts(String name, boolean includeInactive, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        PanacheQuery<Product> query = productRepository.searchByName(name, includeInactive);
        long total = query.count();
        List<Product> products = productRepository.findPage(query, safePage, safeSize);
        Map<Long, String> categoryMap = buildCategoryNameMap();

        List<ProductResponse> items = products.stream()
                .map(p -> ProductResponse.fromEntity(p, categoryMap.getOrDefault(p.getCategoryId(), "Khác")))
                .collect(Collectors.toList());

        return new PageResponse<>(items, safePage, safeSize, total);
    }

    public PageResponse<ProductResponse> listProductsByCategory(Long categoryId, int page, int size) {
        if (categoryRepository.findByIdOptional(categoryId).isEmpty()) {
            throw new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy danh mục id=" + categoryId);
        }
        return listProducts(categoryId, null, false, page, size);
    }

    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy sản phẩm id=" + id));
        String categoryName = categoryRepository.findByIdOptional(product.getCategoryId())
                .map(Category::getName)
                .orElse("Khác");
        return ProductResponse.fromEntity(product, categoryName);
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Category category = categoryRepository.findByIdOptional(request.getCategoryId())
                .orElseThrow(() -> new ApiException(Response.Status.BAD_REQUEST, "Danh mục không tồn tại id=" + request.getCategoryId()));

        Product product = new Product();
        product.setCategoryId(category.getId());
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        product.setPrice(request.getPrice());
        product.setImageUrl(request.getImageUrl() != null ? request.getImageUrl().trim() : null);
        product.setActive(request.getActive() != null ? request.getActive() : true);
        product.setFeatured(request.getFeatured() != null ? request.getFeatured() : false);

        productRepository.persist(product);
        LOG.infof("Created product id=%d name=%s price=%s", product.getId(), product.getName(), product.getPrice());
        return ProductResponse.fromEntity(product, category.getName());
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy sản phẩm id=" + id));

        Category category = categoryRepository.findByIdOptional(request.getCategoryId())
                .orElseThrow(() -> new ApiException(Response.Status.BAD_REQUEST, "Danh mục không tồn tại id=" + request.getCategoryId()));

        product.setCategoryId(category.getId());
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        product.setPrice(request.getPrice());
        product.setImageUrl(request.getImageUrl() != null ? request.getImageUrl().trim() : null);
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }
        if (request.getFeatured() != null) {
            product.setFeatured(request.getFeatured());
        }

        productRepository.persist(product);
        LOG.infof("Updated product id=%d name=%s", product.getId(), product.getName());
        return ProductResponse.fromEntity(product, category.getName());
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findByIdOptional(id)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND, "Không tìm thấy sản phẩm id=" + id));
        product.setActive(false);
        productRepository.persist(product);
        LOG.infof("Soft-deactivated product id=%d", id);
    }

    /**
     * Exports structured product documents for AI Chatbot RAG knowledge ingestion.
     */
    public List<ProductKnowledgeItem> exportKnowledgeDocuments() {
        Map<Long, Category> categoryMap = categoryRepository.listAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
        NumberFormat vndFormat = NumberFormat.getInstance(Locale.of("vi", "VN"));

        return productRepository.listAllActive().stream()
                .filter(p -> {
                    Category cat = categoryMap.get(p.getCategoryId());
                    return cat != null && Boolean.TRUE.equals(cat.getActive());
                })
                .map(p -> {
                    Category cat = categoryMap.get(p.getCategoryId());
                    ProductKnowledgeItem item = new ProductKnowledgeItem();
                    item.setProductId(p.getId());
                    item.setCategoryId(p.getCategoryId());
                    item.setCategoryName(cat.getName());
                    item.setName(p.getName());
                    item.setDescription(p.getDescription());
                    item.setPrice(p.getPrice());
                    item.setActive(p.getActive());
                    item.setFeatured(p.getFeatured());
                    item.setImageUrl(p.getImageUrl());
                    item.setUpdatedAt(p.getUpdatedAt());

                    String formattedPrice = vndFormat.format(p.getPrice()) + " VNĐ";
                    String featuredTag = Boolean.TRUE.equals(p.getFeatured()) ? "Món nổi bật bán chạy. " : "";
                    String desc = (p.getDescription() != null && !p.getDescription().isBlank())
                            ? p.getDescription()
                            : "Món ngon đặc trưng của cửa hàng.";
                    item.setDocumentText(String.format(
                            "Món ăn: %s (Mã SP: %d). Danh mục: %s. Giá bán: %s. %sMô tả chi tiết: %s",
                            p.getName(), p.getId(), cat.getName(), formattedPrice, featuredTag, desc
                    ));
                    return item;
                })
                .collect(Collectors.toList());
    }
}
