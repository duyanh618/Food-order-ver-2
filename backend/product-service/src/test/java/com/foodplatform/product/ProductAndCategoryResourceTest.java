package com.foodplatform.product;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ProductAndCategoryResourceTest {

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    private static Long createdCategoryId;
    private static Long createdProductId;

    private String generateTestToken(Long userId, String email, String role) {
        SecretKey key = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return Jwt.issuer(issuer)
                .subject(String.valueOf(userId))
                .upn(email)
                .groups(Set.of(role))
                .expiresIn(Duration.ofMinutes(15))
                .jws()
                .algorithm(SignatureAlgorithm.HS256)
                .sign(key);
    }

    @Test
    @Order(1)
    public void testPublicListCategoriesAndProducts() {
        given()
                .when()
                .get("/api/categories")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(4));

        given()
                .when()
                .get("/api/products")
                .then()
                .statusCode(200)
                .body("items.size()", greaterThanOrEqualTo(10))
                .body("totalElements", greaterThanOrEqualTo(10));
    }

    @Test
    @Order(2)
    public void testPublicSearchAndKnowledgeExport() {
        given()
                .queryParam("name", "cay")
                .when()
                .get("/api/products/search")
                .then()
                .statusCode(200)
                .body("items.size()", greaterThanOrEqualTo(3));

        given()
                .when()
                .get("/api/products/knowledge")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(10))
                .body("[0].documentText", containsString("Món ăn:"));
    }

    @Test
    @Order(3)
    public void testCustomerForbiddenFromCreatingCategoryOrProduct() {
        String customerToken = generateTestToken(3L, "customer@foodplatform.local", "CUSTOMER");

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Unauthorized Category", "description", "Should fail"))
                .when()
                .post("/api/categories")
                .then()
                .statusCode(403);
    }

    @Test
    @Order(4)
    public void testManagerCanCreateUpdateAndDeleteCategoryAndProduct() {
        String managerToken = generateTestToken(2L, "manager@foodplatform.local", "MANAGER");

        // Create Category
        Integer catId = given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Món Chay Thanh Đạm",
                        "description", "Các món chay dinh dưỡng mỗi ngày",
                        "active", true
                ))
                .when()
                .post("/api/categories")
                .then()
                .statusCode(201)
                .body("name", equalTo("Món Chay Thanh Đạm"))
                .extract()
                .path("id");
        createdCategoryId = catId.longValue();

        // Create Product
        Integer prodId = given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "categoryId", createdCategoryId,
                        "name", "Phở Chay Nấm Đùi Gà",
                        "description", "Nước dùng rau củ ngọt thanh cùng nấm đùi gà",
                        "price", 48000,
                        "imageUrl", "https://example.com/phochay.jpg",
                        "active", true,
                        "featured", true
                ))
                .when()
                .post("/api/products")
                .then()
                .statusCode(201)
                .body("name", equalTo("Phở Chay Nấm Đùi Gà"))
                .body("categoryName", equalTo("Món Chay Thanh Đạm"))
                .extract()
                .path("id");
        createdProductId = prodId.longValue();

        // Update Product
        given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "categoryId", createdCategoryId,
                        "name", "Phở Chay Nấm Đùi Gà Đặc Biệt",
                        "description", "Nước dùng rau củ ngọt thanh cùng nấm đùi gà và đậu hũ",
                        "price", 52000,
                        "imageUrl", "https://example.com/phochay.jpg",
                        "active", true,
                        "featured", false
                ))
                .when()
                .put("/api/products/" + createdProductId)
                .then()
                .statusCode(200)
                .body("name", equalTo("Phở Chay Nấm Đùi Gà Đặc Biệt"));

        // Soft Delete Product
        given()
                .header("Authorization", "Bearer " + managerToken)
                .when()
                .delete("/api/products/" + createdProductId)
                .then()
                .statusCode(204);

        // Verify soft deleted product has active=false
        given()
                .when()
                .get("/api/products/" + createdProductId)
                .then()
                .statusCode(200)
                .body("active", equalTo(false));
    }
}
