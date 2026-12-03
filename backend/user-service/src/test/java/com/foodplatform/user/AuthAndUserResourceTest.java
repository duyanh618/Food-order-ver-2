package com.foodplatform.user;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AuthAndUserResourceTest {

    private static String customerToken;

    @Test
    @Order(1)
    public void testRegisterNewCustomerSuccess() {
        customerToken = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", "newuser@foodplatform.local",
                        "password", "Secret123",
                        "fullName", "Le Thi Test",
                        "phone", "0912345678",
                        "address", "12 Nguyen Hue, HCMC"
                ))
                .when()
                .post("/api/auth/register")
                .then()
                .log().ifValidationFails()
                .statusCode(201)
                .body("accessToken", notNullValue())
                .body("tokenType", equalTo("Bearer"))
                .body("user.email", equalTo("newuser@foodplatform.local"))
                .body("user.role", equalTo("CUSTOMER"))
                .body("user.passwordHash", nullValue())
                .extract()
                .path("accessToken");
    }

    @Test
    @Order(2)
    public void testRegisterDuplicateEmailConflict() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", "newuser@foodplatform.local",
                        "password", "Secret123",
                        "fullName", "Duplicate User"
                ))
                .when()
                .post("/api/auth/register")
                .then()
                .log().ifValidationFails()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    @Order(3)
    public void testGetAndUpdateCurrentUserProfile() {
        given()
                .header("Authorization", "Bearer " + customerToken)
                .when()
                .get("/api/users/me")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("email", equalTo("newuser@foodplatform.local"))
                .body("fullName", equalTo("Le Thi Test"));

        given()
                .header("Authorization", "Bearer " + customerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "fullName", "Le Thi Updated",
                        "phone", "0988888888",
                        "address", "99 Le Loi, HCMC"
                ))
                .when()
                .put("/api/users/me")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("fullName", equalTo("Le Thi Updated"))
                .body("phone", equalTo("0988888888"));
    }

    @Test
    @Order(4)
    public void testCustomerCannotAccessAdminEndpoint() {
        given()
                .header("Authorization", "Bearer " + customerToken)
                .when()
                .get("/api/users")
                .then()
                .log().ifValidationFails()
                .statusCode(403);
    }

    @Test
    @Order(5)
    public void testSeededAdminLoginAndListUsers() {
        String adminToken = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", "admin@foodplatform.local",
                        "password", "Admin@123"
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("user.role", equalTo("ADMIN"))
                .extract()
                .path("accessToken");

        given()
                .header("Authorization", "Bearer " + adminToken)
                .when()
                .get("/api/users")
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(4));
    }

    @Test
    @Order(6)
    public void testLoginWrongPasswordUnauthorized() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "email", "admin@foodplatform.local",
                        "password", "WrongPassword"
                ))
                .when()
                .post("/api/auth/login")
                .then()
                .log().ifValidationFails()
                .statusCode(401);
    }
}
