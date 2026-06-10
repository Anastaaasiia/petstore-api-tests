package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@Epic("Store API")
@Feature("Place Order")
public class PlaceOrderTest {

    private StoreApi api;

    @BeforeClass
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    // ── Happy path tests ──────────────────────────────────────────────────────

    @Test
    @Story("HP-02: Place valid order with all fields")
    @Severity(SeverityLevel.CRITICAL)
    public void placeOrder_withAllValidFields_returns200AndEchosBody() {
        Order request = new OrderBuilder()
                .withId(5001).withPetId(1).withQuantity(2)
                .withShipDate("2026-06-10T10:00:00.000Z")
                .withStatus("placed").withComplete(true)
                .build();
        try {
            Response raw = api.placeOrder(request);
            Order response = raw.as(Order.class);

            assertThat(raw.statusCode()).isEqualTo(200);
            assertThat(response.getId()).isEqualTo(5001L);
            assertThat(response.getPetId()).isEqualTo(1L);
            assertThat(response.getQuantity()).isEqualTo(2);
            assertThat(response.getStatus()).isEqualTo("placed");
            assertThat(response.isComplete()).isTrue();
        } finally {
            try { api.deleteOrder(5001L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-06: Client-supplied positive id is honored")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withPositiveClientId_persistsExactId() {
        Order request = new OrderBuilder()
                .withId(5002).withPetId(1).withQuantity(1).withStatus("placed")
                .build();
        try {
            Response raw = api.placeOrder(request);
            assertThat(raw.statusCode()).isEqualTo(200);
            assertThat(raw.jsonPath().getLong("id"))
                    .as("Client-supplied id should be preserved → actual: %d", raw.jsonPath().getLong("id"))
                    .isEqualTo(5002L);

            Response fetched = api.getOrder(5002L);
            assertThat(fetched.jsonPath().getLong("id")).isEqualTo(5002L);
        } finally {
            try { api.deleteOrder(5002L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-07: POST same id twice upserts to latest values")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_sameIdTwice_upsertToLatestValues() {
        try {
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(111).withQuantity(1).withStatus("placed").build());
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(222).withQuantity(9).withStatus("delivered").build());

            Response fetched = api.getOrder(5003L);
            assertThat(fetched.statusCode()).isEqualTo(200);
            assertThat(fetched.jsonPath().getLong("petId")).isEqualTo(222L);
            assertThat(fetched.jsonPath().getInt("quantity")).isEqualTo(9);
            assertThat(fetched.jsonPath().getString("status")).isEqualTo("delivered");
        } finally {
            try { api.deleteOrder(5003L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-08: XML response via Accept header")
    @Severity(SeverityLevel.MINOR)
    public void placeOrder_withXmlAcceptHeader_returns200Xml() {
        try {
            Response response = given()
                    .spec(new RequestSpecBuilder()
                            .setBaseUri(EnvConfig.getInstance().getBaseUrl())
                            .addHeader("api_key", EnvConfig.getInstance().getApiKey())
                            .setContentType(ContentType.JSON)
                            .addHeader("Accept", "application/xml")
                            .build())
                    .body("{\"id\":5004,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"complete\":false}")
                    .when().post("/store/order");

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.contentType()).contains("application/xml");
        } finally {
            try { api.deleteOrder(5004L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-10: POST with only required fields succeeds")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withOnlyRequiredFields_returns200() {
        Order request = new OrderBuilder().withId(5005).withPetId(1).build();
        try {
            Response raw = api.placeOrder(request);
            assertThat(raw.statusCode()).isEqualTo(200);
            assertThat(raw.jsonPath().getLong("id")).isEqualTo(5005L);
        } finally {
            try { api.deleteOrder(5005L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-11a: POST with status approved")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withApprovedStatus_returns200() {
        Order request = new OrderBuilder().withId(5006).withPetId(1).withStatus("approved").build();
        try {
            Response raw = api.placeOrder(request);
            assertThat(raw.statusCode()).isEqualTo(200);
            assertThat(raw.jsonPath().getString("status")).isEqualTo("approved");
        } finally {
            try { api.deleteOrder(5006L); } catch (Throwable ignored) {}
        }
    }

    @Test
    @Story("HP-11b: POST with status delivered")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withDeliveredStatus_returns200() {
        Order request = new OrderBuilder().withId(5007).withPetId(1).withStatus("delivered").build();
        try {
            Response raw = api.placeOrder(request);
            assertThat(raw.statusCode()).isEqualTo(200);
            assertThat(raw.jsonPath().getString("status")).isEqualTo("delivered");
        } finally {
            try { api.deleteOrder(5007L); } catch (Throwable ignored) {}
        }
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-02: Wrong-typed body returns 500 instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void placeOrder_withWrongTypes_returns400() {
        // quantity as String — cannot be expressed via typed DTO
        Response response = api.placeOrder("{\"id\":5010,\"petId\":1,\"quantity\":\"five\",\"status\":\"placed\"}");

        assertThat(response.statusCode())
                .as("Order with wrong field types — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        assertThat(response.jsonPath().getString("message"))
                .as("Error message must not expose internal exception class")
                .doesNotContain("Exception");
        // Fails: returns 500 with "something bad happened"
    }

    @Test
    @Story("BUG-05: Invalid status enum value accepted")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withInvalidStatusEnum_returns400() {
        Order orderWithInvalidStatus = new OrderBuilder()
                .withId(5011).withPetId(1).withQuantity(1).withStatus("BANANA").build();
        Response response = api.placeOrder(orderWithInvalidStatus);

        assertThat(response.statusCode())
                .as("Order with invalid status 'BANANA' — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        assertThat(response.jsonPath().getString("message"))
                .as("Error response should contain a message")
                .isNotNull();
        // Fails: returns 200 and persists status "BANANA"
    }

    @Test
    @Story("BUG-06: Empty body accepted and returns garbage id")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withEmptyBody_returns400() {
        Order emptyOrder = new OrderBuilder().build();
        Response response = api.placeOrder(emptyOrder);

        assertThat(response.statusCode())
                .as("Place order with empty body — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 200 with near-Long.MAX_VALUE random id
    }

    @Test
    @Story("BUG-07: Non-positive id silently replaced with random huge id")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withZeroId_honorsIdOrRejects() {
        Order orderWithZeroId = new OrderBuilder()
                .withId(0).withPetId(1).withQuantity(1).withStatus("placed").build();
        Response response = api.placeOrder(orderWithZeroId);

        assertThat(response.statusCode())
                .as("Order with id=0 — expected 400 or id=0 preserved, actual status: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 200 with random ~19-digit id
    }

    @Test
    @Story("BUG-08: Negative quantity accepted")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withNegativeQuantity_returns400() {
        Order orderWithNegativeQuantity = new OrderBuilder()
                .withId(5012).withPetId(1).withQuantity(-5).withStatus("placed").build();
        Response response = api.placeOrder(orderWithNegativeQuantity);

        assertThat(response.statusCode())
                .as("Order with negative quantity -5 — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 200 and stores quantity -5
    }

    @Test
    @Story("BUG-09: Unknown fields silently accepted without documented lenient behavior")
    @Severity(SeverityLevel.MINOR)
    public void placeOrder_withUnknownFields_returns400() {
        Response response = api.placeOrder(
                "{\"id\":5013,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"hacker\":\"<script>alert(1)</script>\"}");

        assertThat(response.statusCode())
                .as("Order with unknown fields — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Note: strict schema rejection is undocumented; Robustness Principle may apply.
        // Fails: returns 200
    }
}
