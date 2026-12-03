package com.foodplatform.ai;

import com.foodplatform.ai.client.ProductClient;
import com.foodplatform.ai.client.ProductKnowledgeItemDto;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AiChatbotResourceTest {

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    @InjectMock
    @RestClient
    ProductClient productClient;

    private String generateTestToken(Long userId, String email, String role) {
        SecretKey key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return Jwt.issuer(issuer)
                .subject(String.valueOf(userId))
                .upn(email)
                .claim("email", email)
                .groups(Set.of(role))
                .expiresIn(Duration.ofMinutes(15))
                .jws()
                .algorithm(SignatureAlgorithm.HS256)
                .sign(key);
    }

    @BeforeEach
    public void setupMockMenu() {
        ProductKnowledgeItemDto bunBo = new ProductKnowledgeItemDto();
        bunBo.setProductId(1L);
        bunBo.setCategoryId(1L);
        bunBo.setCategoryName("Món Nước & Bún Phở");
        bunBo.setName("Bún Bò Huế Đặc Biệt Cay");
        bunBo.setDescription("Nước dùng hầm xương bò đậm đà, sa tế ớt cay nồng, chả cua, bắp bò, phù hợp ăn tối no bụng.");
        bunBo.setPrice(new BigDecimal("65000.00"));
        bunBo.setActive(true);
        bunBo.setFeatured(true);
        bunBo.setImageUrl("https://example.com/bunbo.jpg");

        ProductKnowledgeItemDto miCay = new ProductKnowledgeItemDto();
        miCay.setProductId(2L);
        miCay.setCategoryId(1L);
        miCay.setCategoryName("Món Nước & Bún Phở");
        miCay.setName("Mì Cay Hải Sản 7 Cấp Độ");
        miCay.setDescription("Mì Hàn Quốc cay nồng kèm tôm, mực tươi, xúc xích và kim chi.");
        miCay.setPrice(new BigDecimal("75000.00"));
        miCay.setActive(true);
        miCay.setFeatured(true);
        miCay.setImageUrl("https://example.com/micay.jpg");

        ProductKnowledgeItemDto lauHaiSan = new ProductKnowledgeItemDto();
        lauHaiSan.setProductId(3L);
        lauHaiSan.setCategoryId(2L);
        lauHaiSan.setCategoryName("Lẩu & Món Nhóm");
        lauHaiSan.setName("Lẩu Thái Hải Sản Chua Cay");
        lauHaiSan.setDescription("Nồi lẩu Thái chua cay đậm vị cho 2-3 người ăn tối.");
        lauHaiSan.setPrice(new BigDecimal("220000.00"));
        lauHaiSan.setActive(true);
        lauHaiSan.setFeatured(false);

        ProductKnowledgeItemDto traDao = new ProductKnowledgeItemDto();
        traDao.setProductId(4L);
        traDao.setCategoryId(3L);
        traDao.setCategoryName("Đồ Uống & Giải Khát");
        traDao.setName("Trà Đào Cam Sả");
        traDao.setDescription("Trà đào thanh mát giải nhiệt, không cay, ngọt dịu.");
        traDao.setPrice(new BigDecimal("35000.00"));
        traDao.setActive(true);
        traDao.setFeatured(true);

        ProductKnowledgeItemDto inactiveDish = new ProductKnowledgeItemDto();
        inactiveDish.setProductId(99L);
        inactiveDish.setCategoryId(1L);
        inactiveDish.setCategoryName("Món Ngừng Bán");
        inactiveDish.setName("Phở Bò Ngừng Phục Vụ");
        inactiveDish.setPrice(new BigDecimal("50000.00"));
        inactiveDish.setActive(false);

        Mockito.when(productClient.getKnowledgeDocuments())
                .thenReturn(List.of(bunBo, miCay, lauHaiSan, traDao, inactiveDish));
    }

    @Test
    @Order(1)
    public void testCustomerCannotReindexKnowledge() {
        String customerToken = generateTestToken(10L, "khach1@foodplatform.local", "CUSTOMER");

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/ai/knowledge/reindex")
                .then()
                .statusCode(403);
    }

    @Test
    @Order(2)
    public void testManagerReindexesKnowledgeAndHealthReportsChunks() {
        String managerToken = generateTestToken(2L, "manager@foodplatform.local", "MANAGER");

        given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/ai/knowledge/reindex")
                .then()
                .statusCode(200)
                .body("totalProductsFetched", equalTo(4))
                .body("totalChunksIndexed", greaterThanOrEqualTo(4))
                .body("embeddingDimension", equalTo(384));

        given()
                .when()
                .get("/api/ai/health")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("indexedProductsCount", equalTo(4));
    }

    @Test
    @Order(3)
    public void testRagChatRecommendsSpicyDinnerDishesUnder100k() {
        String sessionId = given()
                .contentType(ContentType.JSON)
                .body(Map.of("message", "Tôi muốn món cay, dưới 100.000 đồng, phù hợp ăn tối thì nên chọn gì?"))
                .when()
                .post("/api/ai/chat")
                .then()
                .statusCode(200)
                .body("grounded", equalTo(true))
                .body("sources.size()", greaterThanOrEqualTo(1))
                .body("sources.productName", hasItems("Bún Bò Huế Đặc Biệt Cay", "Mì Cay Hải Sản 7 Cấp Độ"))
                .body("sources.productName", not(hasItem("Lẩu Thái Hải Sản Chua Cay")))
                .body("sources.productName", not(hasItem("Phở Bò Ngừng Phục Vụ")))
                .body("answer", containsString("Bún Bò Huế"))
                .extract()
                .path("sessionId");

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "sessionId", sessionId,
                        "message", "Có đồ uống nào thanh mát giải nhiệt không?"
                ))
                .when()
                .post("/api/ai/chat")
                .then()
                .statusCode(200)
                .body("sessionId", equalTo(sessionId))
                .body("grounded", equalTo(true))
                .body("sources.productName", hasItem("Trà Đào Cam Sả"));

        given()
                .when()
                .get("/api/ai/sessions/" + sessionId + "/messages")
                .then()
                .statusCode(200)
                .body("size()", equalTo(4));
    }

    @Test
    @Order(4)
    public void testRagChatDoesNotHallucinateWhenNoDishMatchesBudgetOrQuery() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("message", "Tìm giúp tôi món ăn dưới 5.000 đồng"))
                .when()
                .post("/api/ai/chat")
                .then()
                .statusCode(200)
                .body("grounded", equalTo(false))
                .body("sources.size()", equalTo(0))
                .body("answer", containsString("không tìm thấy"));
    }
}
