package com.foodplatform.gateway;

import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@QuarkusTestResource(ApiGatewayTest.MockDownstreamClusterResource.class)
public class ApiGatewayTest {

    @ConfigProperty(name = "app.jwt.secret")
    String jwtSecret;

    @ConfigProperty(name = "app.jwt.issuer")
    String issuer;

    private String createToken(Long userId, String email, String role) {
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

    @Test
    public void testPublicProductRouteProxiesQueryAndCorrelationId() {
        given()
                .header("X-Correlation-Id", "cid-test-12345")
                .queryParam("keyword", "bun")
                .when()
                .get("/api/products")
                .then()
                .statusCode(200)
                .header("X-Correlation-Id", equalTo("cid-test-12345"))
                .body("service", equalTo("product-service"))
                .body("query", equalTo("keyword=bun"))
                .body("receivedCorrelationId", equalTo("cid-test-12345"));
    }

    @Test
    public void testProtectedOrderRouteBlocksAnonymousRequestAtEdge() {
        given()
                .when()
                .get("/api/orders")
                .then()
                .statusCode(401)
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"));
    }

    @Test
    public void testInvalidJwtTokenReturns401JsonFromGatewayFilter() {
        given()
                .header("Authorization", "Bearer invalid.jwt.token")
                .when()
                .get("/api/orders")
                .then()
                .statusCode(401)
                .body("status", equalTo(401))
                .body("error", equalTo("Unauthorized"))
                .body("message", containsString("Phiên đăng nhập không hợp lệ"));
    }

    @Test
    public void testAuthenticatedCustomerCanAccessOrdersWithInjectedUserHeaders() {
        String customerToken = createToken(42L, "khach42@foodplatform.local", "CUSTOMER");

        given()
                .header("Authorization", "Bearer " + customerToken)
                .when()
                .get("/api/orders")
                .then()
                .statusCode(200)
                .body("service", equalTo("order-service"))
                .body("forwardedUserId", equalTo("42"))
                .body("forwardedUserEmail", equalTo("khach42@foodplatform.local"))
                .body("forwardedUserRole", equalTo("CUSTOMER"));
    }

    @Test
    public void testRoleEnforcementOnAiKnowledgeReindex() {
        String customerToken = createToken(10L, "customer@foodplatform.local", "CUSTOMER");
        String managerToken = createToken(2L, "manager@foodplatform.local", "MANAGER");

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/ai/knowledge/reindex")
                .then()
                .statusCode(403);

        given()
                .header("Authorization", "Bearer " + managerToken)
                .contentType(ContentType.JSON)
                .when()
                .post("/api/ai/knowledge/reindex")
                .then()
                .statusCode(200)
                .body("service", equalTo("ai-chatbot-service"))
                .body("reindexed", equalTo(true));
    }

    @Test
    public void testGuestCartRouteAllowedWithoutToken() {
        given()
                .header("X-Session-Id", "guest-sess-999")
                .contentType(ContentType.JSON)
                .body(Map.of("productId", 1, "quantity", 2))
                .when()
                .post("/api/cart/items")
                .then()
                .statusCode(200)
                .body("service", equalTo("order-service"))
                .body("sessionId", equalTo("guest-sess-999"));
    }

    @Test
    public void testAggregatedGatewayHealthReportsAllDownstreamServicesUp() {
        given()
                .when()
                .get("/api/gateway/health")
                .then()
                .statusCode(200)
                .body("gateway", equalTo("api-gateway"))
                .body("status", equalTo("UP"))
                .body("services.size()", equalTo(4))
                .body("services.status", everyItem(equalTo("UP")));
    }

    @Test
    public void testAuthRateLimitingReturns429WhenThresholdExceeded() {
        for (int i = 0; i < 5; i++) {
            given()
                    .header("X-Forwarded-For", "198.51.100.77")
                    .contentType(ContentType.JSON)
                    .body(Map.of("email", "test@foodplatform.local", "password", "123456"))
                    .when()
                    .post("/api/auth/login")
                    .then()
                    .statusCode(200);
        }

        given()
                .header("X-Forwarded-For", "198.51.100.77")
                .contentType(ContentType.JSON)
                .body(Map.of("email", "test@foodplatform.local", "password", "123456"))
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(429)
                .header("Retry-After", notNullValue())
                .body("status", equalTo(429));
    }

    public static class MockDownstreamClusterResource implements QuarkusTestResourceLifecycleManager {
        private HttpServer userServer;
        private HttpServer productServer;
        private HttpServer orderServer;
        private HttpServer aiServer;

        @Override
        public Map<String, String> start() {
            try {
                userServer = startMockServer("user-service");
                productServer = startMockServer("product-service");
                orderServer = startMockServer("order-service");
                aiServer = startMockServer("ai-chatbot-service");

                return Map.of(
                        "app.gateway.services.user-url", "http://localhost:" + userServer.getAddress().getPort(),
                        "app.gateway.services.product-url", "http://localhost:" + productServer.getAddress().getPort(),
                        "app.gateway.services.order-url", "http://localhost:" + orderServer.getAddress().getPort(),
                        "app.gateway.services.ai-url", "http://localhost:" + aiServer.getAddress().getPort()
                );
            } catch (IOException e) {
                throw new RuntimeException("Failed to start mock downstream servers", e);
            }
        }

        private HttpServer startMockServer(String serviceName) throws IOException {
            HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                String query = exchange.getRequestURI().getRawQuery();
                String cid = exchange.getRequestHeaders().getFirst("X-Correlation-Id");
                String uid = exchange.getRequestHeaders().getFirst("X-User-Id");
                String uemail = exchange.getRequestHeaders().getFirst("X-User-Email");
                String urole = exchange.getRequestHeaders().getFirst("X-User-Role");
                String sid = exchange.getRequestHeaders().getFirst("X-Session-Id");

                String json = String.format(
                        "{\"service\":\"%s\",\"path\":\"%s\",\"query\":\"%s\",\"receivedCorrelationId\":\"%s\",\"forwardedUserId\":\"%s\",\"forwardedUserEmail\":\"%s\",\"forwardedUserRole\":\"%s\",\"sessionId\":\"%s\",\"reindexed\":true,\"status\":\"UP\"}",
                        serviceName,
                        path,
                        query != null ? query : "",
                        cid != null ? cid : "",
                        uid != null ? uid : "",
                        uemail != null ? uemail : "",
                        urole != null ? urole : "",
                        sid != null ? sid : ""
                );

                byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            server.start();
            return server;
        }

        @Override
        public void stop() {
            if (userServer != null) userServer.stop(0);
            if (productServer != null) productServer.stop(0);
            if (orderServer != null) orderServer.stop(0);
            if (aiServer != null) aiServer.stop(0);
        }
    }
}
