package com.foodplatform.product.config;

import com.foodplatform.product.entity.Category;
import com.foodplatform.product.entity.Product;
import com.foodplatform.product.repository.CategoryRepository;
import com.foodplatform.product.repository.ProductRepository;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.math.BigDecimal;

@ApplicationScoped
public class DataSeeder {

    private static final Logger LOG = Logger.getLogger(DataSeeder.class);

    @ConfigProperty(name = "app.seed.enabled", defaultValue = "true")
    boolean seedEnabled;

    @Inject
    CategoryRepository categoryRepository;

    @Inject
    ProductRepository productRepository;

    @Transactional
    public void onStart(@Observes StartupEvent ev) {
        if (!seedEnabled || categoryRepository.count() > 0) {
            return;
        }

        Category monNuoc = createCategory("Món Nước & Bún Phở", "Các món phở, bún bò, mì cay nóng hổi đậm đà hương vị truyền thống");
        Category comMonMan = createCategory("Cơm & Món Mặn", "Cơm tấm, cơm gà, cơm chiên no bụng phù hợp bữa trưa và bữa tối");
        Category doAnNhanh = createCategory("Đồ Ăn Nhanh & Gà Rán", "Gà rán giòn rụm, burger, khoai tây chiên và món ăn vặt");
        Category doUong = createCategory("Đồ Uống & Trà Trái Cây", "Trà đào, trà sữa, nước ép tươi mát giải nhiệt");

        createProduct(monNuoc.getId(), "Bún Bò Huế Đặc Biệt Cay",
                "Nước dùng ninh xương bò 12 tiếng thơm mùi sả ruốc, kèm chả cua, nạm bò, giò heo và sa tế ớt cay nồng. Rất phù hợp ăn tối hoặc ngày se lạnh.",
                new BigDecimal("65000"), "https://images.unsplash.com/photo-1582878826629-29b7ad1cdc43?w=600", true);

        createProduct(monNuoc.getId(), "Mì Cay Hải Sản 7 Cấp Độ",
                "Mì Hàn Quốc nấu cùng tôm sú, mực tươi, xúc xích, kim chi cải thảo và nước súp ớt cay xé lưỡi tùy chọn cấp độ 1-7. Phù hợp ăn tối ấm bụng.",
                new BigDecimal("75000"), "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=600", true);

        createProduct(monNuoc.getId(), "Phở Bò Tái Nạm Truyền Thống",
                "Bánh phở mềm dai, thịt bò tái mềm ngọt, nước dùng thanh ngọt vị quế hồi, không cay, phù hợp cả bữa sáng, trưa và tối.",
                new BigDecimal("55000"), "https://images.unsplash.com/photo-1555126634-323283e090fa?w=600", true);

        createProduct(comMonMan.getId(), "Cơm Gà Xối Mỡ Sốt Cay Tỏi Ớt",
                "Đùi gà góc tư chiên da giòn rụm phủ sốt mắm tỏi ớt cay đậm đà, ăn kèm cơm chiên tỏi thơm lừng và dưa leo. Rất hợp cho bữa tối.",
                new BigDecimal("58000"), "https://images.unsplash.com/photo-1604908176997-125f25cc6f3d?w=600", true);

        createProduct(comMonMan.getId(), "Cơm Tấm Sườn Bì Chả Trứng",
                "Sườn cốt lết nướng mật ong thơm mềm, bì thính, chả trứng hấp và nước mắm chua ngọt truyền thống.",
                new BigDecimal("62000"), "https://images.unsplash.com/photo-1512058564366-18510be2db19?w=600", false);

        createProduct(comMonMan.getId(), "Lẩu Thái Hải Sản Chua Cay (Phần Lớn 2-3 Người)",
                "Nồi lẩu Thái Tomyum chua cay đậm vị lá chanh sả ớt với tôm, mực, nghêu, cá viên và rau nấm tổng hợp cho bữa tối nhóm.",
                new BigDecimal("220000"), "https://images.unsplash.com/photo-1548943487-a2e4e43b4853?w=600", true);

        createProduct(doAnNhanh.getId(), "Gà Rán Sốt Cay Hàn Quốc (3 Miếng)",
                "3 miếng gà rán giòn tan phủ lớp sốt Gochujang cay ngọt rắc mè rang, ăn vặt hoặc ăn tối đều hấp dẫn.",
                new BigDecimal("85000"), "https://images.unsplash.com/photo-1626082927389-6cd097cdc6ec?w=600", true);

        createProduct(doAnNhanh.getId(), "Burger Bò Phô Mai Hai Tầng",
                "Bánh burger mềm nướng bơ với 2 lớp thịt bò Úc nướng lửa hồng, phô mai Cheddar tan chảy và sốt BBQ.",
                new BigDecimal("79000"), "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600", false);

        createProduct(doUong.getId(), "Trà Đào Cam Sả",
                "Trà đen ủ lạnh thanh mát kết hợp đào miếng giòn ngọt, cam vàng tươi và hương sả dịu nhẹ.",
                new BigDecimal("35000"), "https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=600", true);

        createProduct(doUong.getId(), "Trà Sữa Trân Châu Đường Đen",
                "Trà sữa đậm vị trà kết hợp sữa tươi thanh trùng và trân châu đường đen nấu dẻo mềm.",
                new BigDecimal("39000"), "https://images.unsplash.com/photo-1558857563-b371033873b8?w=600", false);

        LOG.info("Seeded default categories and Vietnamese food products.");
    }

    private Category createCategory(String name, String description) {
        Category c = new Category();
        c.setName(name);
        c.setDescription(description);
        c.setActive(true);
        categoryRepository.persist(c);
        return c;
    }

    private void createProduct(Long categoryId, String name, String description, BigDecimal price, String imageUrl, boolean featured) {
        Product p = new Product();
        p.setCategoryId(categoryId);
        p.setName(name);
        p.setDescription(description);
        p.setPrice(price);
        p.setImageUrl(imageUrl);
        p.setActive(true);
        p.setFeatured(featured);
        productRepository.persist(p);
    }
}
