package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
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
                .withId(5001)
                .withPetId(1)
                .withQuantity(2)
                .withShipDate("2026-06-10T10:00:00.000Z")
                .withStatus("placed")
                .withComplete(true)
                .build();

        try {
            Order response = api.placeOrder(request);
            assertThat(response.getId()).isEqualTo(5001);
            assertThat(response.getPetId()).isEqualTo(1);
            assertThat(response.getQuantity()).isEqualTo(2);
            assertThat(response.getStatus()).isEqualTo("placed");
            assertThat(response.isComplete()).isTrue();
        } finally {
            try { api.deleteOrder(5001); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-06: Client-supplied positive id is honored")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withPositiveClientId_persistsExactId() {
        Order request = new OrderBuilder()
                .withId(5002)
                .withPetId(1)
                .withQuantity(1)
                .withStatus("placed")
                .build();

        try {
            Order response = api.placeOrder(request);
            assertThat(response.getId()).isEqualTo(5002);

            Order fetched = api.getOrder(5002);
            assertThat(fetched.getId()).isEqualTo(5002);
        } finally {
            try { api.deleteOrder(5002); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-07: POST same id twice upserts to latest values")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_sameIdTwice_upsertToLatestValues() {
        try {
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(111).withQuantity(1).withStatus("placed").build());
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(222).withQuantity(9).withStatus("delivered").build());

            Order fetched = api.getOrder(5003);
            assertThat(fetched.getPetId()).isEqualTo(222);
            assertThat(fetched.getQuantity()).isEqualTo(9);
            assertThat(fetched.getStatus()).isEqualTo("delivered");
        } finally {
            try { api.deleteOrder(5003); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-08: XML response via Accept header")
    @Severity(SeverityLevel.MINOR)
    public void placeOrder_withXmlAcceptHeader_returns200Xml() {
        try {
            given().spec(new RequestSpecBuilder()
                        .setBaseUri(EnvConfig.getInstance().getBaseUrl())
                        .addHeader("api_key", EnvConfig.getInstance().getApiKey())
                        .setContentType(ContentType.JSON)
                        .addHeader("Accept", "application/xml")
                        .build())
                    .body("{\"id\":5004,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"complete\":false}")
                    .when().post("/store/order")
                    .then()
                    .statusCode(200)
                    .contentType("application/xml");
        } finally {
            try { api.deleteOrder(5004); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-10: POST with only required fields succeeds")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withOnlyRequiredFields_returns200() {
        Order request = new OrderBuilder()
                .withId(5005)
                .withPetId(1)
                .build();

        try {
            Order response = api.placeOrder(request);
            assertThat(response.getId()).isEqualTo(5005);
        } finally {
            try { api.deleteOrder(5005); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-11a: POST with status approved")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withApprovedStatus_returns200() {
        try {
            Order request = new OrderBuilder().withId(5006).withPetId(1).withStatus("approved").build();
            Order response = api.placeOrder(request);
            assertThat(response.getStatus()).isEqualTo("approved");
        } finally {
            try { api.deleteOrder(5006); } catch (Exception ignored) {}
        }
    }

    @Test
    @Story("HP-11b: POST with status delivered")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withDeliveredStatus_returns200() {
        try {
            Order request = new OrderBuilder().withId(5007).withPetId(1).withStatus("delivered").build();
            Order response = api.placeOrder(request);
            assertThat(response.getStatus()).isEqualTo("delivered");
        } finally {
            try { api.deleteOrder(5007); } catch (Exception ignored) {}
        }
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-02: Wrong-typed body returns 500 instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void placeOrder_withWrongTypes_returns400() {
        // quantity:"five" is a string — client error must return 400 not 500
        api.placeOrderRaw("{\"id\":5010,\"petId\":1,\"quantity\":\"five\",\"status\":\"placed\"}")
                .statusCode(400);
        // Fails: returns 500 {"code":500,"type":"unknown","message":"something bad happened"}
    }

    @Test
    @Story("BUG-05: Invalid status enum value accepted")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withInvalidStatusEnum_returns400() {
        api.placeOrderRaw("{\"id\":5011,\"petId\":1,\"quantity\":1,\"status\":\"BANANA\"}")
                .statusCode(400);
        // Fails: returns 200 and persists status "BANANA"
    }

    @Test
    @Story("BUG-06: Empty body accepted and returns garbage id")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withEmptyBody_returns400() {
        api.placeOrderRaw("{}")
                .statusCode(400);
        // Fails: returns 200 with a near-Long.MAX_VALUE random id
    }

    @Test
    @Story("BUG-07: Non-positive id silently replaced with random huge id")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withZeroId_honorsIdOrRejects() {
        api.placeOrderRaw("{\"id\":0,\"petId\":1,\"quantity\":1,\"status\":\"placed\"}")
                .statusCode(400);
        // Fails: returns 200 with a random ~19-digit id instead of 0
    }

    @Test
    @Story("BUG-08: Negative quantity accepted")
    @Severity(SeverityLevel.NORMAL)
    public void placeOrder_withNegativeQuantity_returns400() {
        api.placeOrderRaw("{\"id\":5012,\"petId\":1,\"quantity\":-5,\"status\":\"placed\"}")
                .statusCode(400);
        // Fails: returns 200 and stores quantity -5
    }

    @Test
    @Story("BUG-09: Unknown fields silently accepted without documented lenient behavior")
    @Severity(SeverityLevel.MINOR)
    public void placeOrder_withUnknownFields_returns400() {
        api.placeOrderRaw("{\"id\":5013,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"hacker\":\"<script>alert(1)</script>\"}")
                .statusCode(400);
        // Note: strict schema rejection is undocumented; Robustness Principle may apply.
        // Fails: returns 200
    }
}
