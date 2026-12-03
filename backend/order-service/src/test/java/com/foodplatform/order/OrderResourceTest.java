package com.foodplatform.order;

import com.foodplatform.order.client.ProductClient;
import com.foodplatform.order.client.ProductSummaryDto;
import com.foodplatform.order.entity.PaymentMethod;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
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
public class OrderResourceTest {

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    @InjectMock
    @RestClient
    ProductClient productClient;

    private static Long createdOrderId;
    private static Long secondOrderId;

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
    public void setupProductMocks() {
        ProductSummaryDto bunBo = new ProductSummaryDto();
        bunBo.setId(1L);
        bunBo.setCategoryId(1L);
        bunBo.setCategoryName("Món Nước & Bún Phở");
        bunBo.setName("Bún Bò Huế Đặc Biệt Cay");
        bunBo.setPrice(new BigDecimal("65000"));
        bunBo.setImageUrl("https://example.com/bunbo.jpg");
        bunBo.setActive(true);

        ProductSummaryDto miCay = new ProductSummaryDto();
        miCay.setId(2L);
        miCay.setCategoryId(1L);
        miCay.setCategoryName("Món Nước & Bún Phở");
        miCay.setName("Mì Cay Hải Sản 7 Cấp Độ");
        miCay.setPrice(new BigDecimal("75000"));
        miCay.setImageUrl("https://example.com/micay.jpg");
        miCay.setActive(true);

        ProductSummaryDto inactiveDish = new ProductSummaryDto();
        inactiveDish.setId(99L);
        inactiveDish.setName("Món Ngừng Bán");
        inactiveDish.setPrice(new BigDecimal("50000"));
        inactiveDish.setActive(false);

        Mockito.when(productClient.getProductById(1L)).thenReturn(bunBo);
        Mockito.when(productClient.getProductById(2L)).thenReturn(miCay);
        Mockito.when(productClient.getProductById(99L)).thenReturn(inactiveDish);
        Mockito.when(productClient.getProductById(999L))
                .thenThrow(new WebApplicationException("Not Found", Response.Status.NOT_FOUND));
    }

    @Test
    @Order(1)
    public void testCustomerCreateOrderSuccessWithFreeShipping() {
        String customerToken = generateTestToken(10L, "khach1@foodplatform.local", "CUSTOMER");

        Integer id = given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "customerName", "Nguyễn Văn Khách",
                        "customerPhone", "0901234567",
                        "deliveryAddress", "25 Lê Lợi, Quận 1, TP.HCM",
                        "paymentMethod", PaymentMethod.COD.name(),
                        "note", "Ít hành, thêm sa tế",
                        "items", List.of(
                                Map.of("productId", 1, "quantity", 2),
                                Map.of("productId", 2, "quantity", 1)
                        )
                ))
                .when()
                .post("/api/orders")
                .then()
                .statusCode(201)
                .body("orderCode", startsWith("ORD-"))
                .body("status", equalTo("PENDING"))
                .body("subtotalAmount", comparesEqualTo(205000.0f))
                .body("shippingFee", comparesEqualTo(0.0f))
                .body("totalAmount", comparesEqualTo(205000.0f))
                .body("items.size()", equalTo(2))
                .extract()
                .path("id");

        createdOrderId = id.longValue();
    }

    @Test
    @Order(2)
    public void testCreateOrderRejectsInactiveOrMissingProduct() {
        String customerToken = generateTestToken(10L, "khach1@foodplatform.local", "CUSTOMER");

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "customerName", "Nguyễn Văn Khách",
                        "customerPhone", "0901234567",
                        "deliveryAddress", "25 Lê Lợi, Quận 1",
                        "items", List.of(Map.of("productId", 99, "quantity", 1))
                ))
                .when()
                .post("/api/orders")
                .then()
                .statusCode(400)
                .body("message", containsString("ngừng phục vụ"));

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "customerName", "Nguyễn Văn Khách",
                        "customerPhone", "0901234567",
                        "deliveryAddress", "25 Lê Lợi, Quận 1",
                        "items", List.of(Map.of("productId", 999, "quantity", 1))
                ))
                .when()
                .post("/api/orders")
                .then()
                .statusCode(400);
    }

    @Test
    @Order(3)
    public void testOtherCustomerCannotViewOrderAndCustomerCannotUpdateStatus() {
        String otherCustomerToken = generateTestToken(20L, "khach2@foodplatform.local", "CUSTOMER");

        given()
                .header("Authorization", "Bearer " + otherCustomerToken)
                .when()
                .get("/api/orders/" + createdOrderId)
                .then()
                .statusCode(403);

        given()
                .header("Authorization", "Bearer " + otherCustomerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("status", "CONFIRMED"))
                .when()
                .patch("/api/orders/" + createdOrderId + "/status")
                .then()
                .statusCode(403);
    }

    @Test
    @Order(4)
    public void testManagerProgressesOrderToCompletedAndChecksStats() {
        String managerToken = generateTestToken(2L, "manager@foodplatform.local", "MANAGER");

        given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("status", "CONFIRMED"))
                .when()
                .patch("/api/orders/" + createdOrderId + "/status")
                .then()
                .statusCode(200)
                .body("status", equalTo("CONFIRMED"));

        given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("status", "COMPLETED"))
                .when()
                .patch("/api/orders/" + createdOrderId + "/status")
                .then()
                .statusCode(200)
                .body("status", equalTo("COMPLETED"))
                .body("paymentStatus", equalTo("PAID"));

        given()
                .header("Authorization", "Bearer " + managerToken)
                .when()
                .get("/api/orders/stats/summary")
                .then()
                .statusCode(200)
                .body("totalOrders", greaterThanOrEqualTo(1))
                .body("completedRevenue", comparesEqualTo(205000.0f));
    }

    @Test
    @Order(5)
    public void testCustomerCanCancelOwnPendingOrder() {
        String customerToken = generateTestToken(10L, "khach1@foodplatform.local", "CUSTOMER");

        Integer id = given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "customerName", "Nguyễn Văn Khách",
                        "customerPhone", "0901234567",
                        "deliveryAddress", "25 Lê Lợi, Quận 1",
                        "items", List.of(Map.of("productId", 1, "quantity", 1))
                ))
                .when()
                .post("/api/orders")
                .then()
                .statusCode(201)
                .body("shippingFee", comparesEqualTo(15000.0f))
                .body("totalAmount", comparesEqualTo(80000.0f))
                .extract()
                .path("id");
        secondOrderId = id.longValue();

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of("reason", "Đổi ý muốn đặt món khác"))
                .when()
                .post("/api/orders/" + secondOrderId + "/cancel")
                .then()
                .statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("cancelReason", equalTo("Đổi ý muốn đặt món khác"));
    }
}
