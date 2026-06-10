package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class PlaceOrderTest {

    private StoreApi api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    // HP-02
    @Test
    public void placeOrder_withAllValidFields_returns200AndEchosBody() {
        Order request = new OrderBuilder()
                .withId(5001).withPetId(1).withQuantity(2)
                .withShipDate("2026-06-10T10:00:00.000Z")
                .withStatus("placed").withComplete(true)
                .build();
        try {
            api.placeOrder(request)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(5001))
                    .body("petId", equalTo(1))
                    .body("quantity", equalTo(2))
                    .body("status", equalTo("placed"))
                    .body("complete", equalTo(true));
        } finally {
            try { api.deleteOrder(5001L); } catch (Throwable ignored) {}
        }
    }

    // HP-06
    @Test
    public void placeOrder_withPositiveClientId_persistsExactId() {
        Order request = new OrderBuilder()
                .withId(5002).withPetId(1).withQuantity(1).withStatus("placed")
                .build();
        try {
            api.placeOrder(request)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(5002));

            api.getOrder(5002L)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(5002));
        } finally {
            try { api.deleteOrder(5002L); } catch (Throwable ignored) {}
        }
    }

    // HP-07
    @Test
    public void placeOrder_sameIdTwice_upsertToLatestValues() {
        try {
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(111).withQuantity(1).withStatus("placed").build());
            api.placeOrder(new OrderBuilder().withId(5003).withPetId(222).withQuantity(9).withStatus("delivered").build());

            api.getOrder(5003L)
                    .then()
                    .statusCode(200)
                    .body("petId", equalTo(222))
                    .body("quantity", equalTo(9))
                    .body("status", equalTo("delivered"));
        } finally {
            try { api.deleteOrder(5003L); } catch (Throwable ignored) {}
        }
    }

    // HP-08
    @Test
    public void placeOrder_withXmlAcceptHeader_returns200Xml() {
        try {
            io.restassured.builder.RequestSpecBuilder specBuilder = new io.restassured.builder.RequestSpecBuilder()
                    .setBaseUri(EnvConfig.getInstance().getBaseUrl())
                    .addHeader("api_key", EnvConfig.getInstance().getApiKey())
                    .setContentType(io.restassured.http.ContentType.JSON)
                    .addHeader("Accept", "application/xml");

            io.restassured.RestAssured.given()
                    .spec(specBuilder.build())
                    .body("{\"id\":5004,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"complete\":false}")
                    .when().post("/store/order")
                    .then()
                    .statusCode(200)
                    .contentType(containsString("application/xml"));
        } finally {
            try { api.deleteOrder(5004L); } catch (Throwable ignored) {}
        }
    }

    // HP-10
    @Test
    public void placeOrder_withOnlyRequiredFields_returns200() {
        Order request = new OrderBuilder().withId(5005).withPetId(1).build();
        try {
            api.placeOrder(request)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(5005));
        } finally {
            try { api.deleteOrder(5005L); } catch (Throwable ignored) {}
        }
    }

    // HP-11a
    @Test
    public void placeOrder_withApprovedStatus_returns200() {
        Order request = new OrderBuilder().withId(5006).withPetId(1).withStatus("approved").build();
        try {
            api.placeOrder(request)
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("approved"));
        } finally {
            try { api.deleteOrder(5006L); } catch (Throwable ignored) {}
        }
    }

    // HP-11b
    @Test
    public void placeOrder_withDeliveredStatus_returns200() {
        Order request = new OrderBuilder().withId(5007).withPetId(1).withStatus("delivered").build();
        try {
            api.placeOrder(request)
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("delivered"));
        } finally {
            try { api.deleteOrder(5007L); } catch (Throwable ignored) {}
        }
    }

    // BUG-02
    @Bug(
        id = "BUG-02",
        description = "Wrong-typed request body causes 500 instead of 400",
        expectedBehavior = "POST with quantity:'five' should return 400 Invalid Order",
        actualBehavior = "Returns 500 with 'something bad happened', leaking that it is a server fault"
    )
    @Test(groups = "bug")
    public void placeOrder_withWrongTypes_returns400() {
        api.placeOrder("{\"id\":5010,\"petId\":1,\"quantity\":\"five\",\"status\":\"placed\"}")
                .then()
                .statusCode(400)
                .body("message", not(containsString("Exception")));
        // Fails: returns 500 with "something bad happened"
    }

    // BUG-05
    @Bug(
        id = "BUG-05",
        description = "Invalid status enum value accepted and persisted",
        expectedBehavior = "POST with status='BANANA' should return 400",
        actualBehavior = "Returns 200 and persists status 'BANANA'"
    )
    @Test(groups = "bug")
    public void placeOrder_withInvalidStatusEnum_returns400() {
        Order orderWithInvalidStatus = new OrderBuilder()
                .withId(5011).withPetId(1).withQuantity(1).withStatus("BANANA").build();
        api.placeOrder(orderWithInvalidStatus)
                .then()
                .statusCode(400);
        // Fails: returns 200 and persists status "BANANA"
    }

    // BUG-06
    @Bug(
        id = "BUG-06",
        description = "Empty request body accepted and assigned garbage id",
        expectedBehavior = "POST with empty body should return 400",
        actualBehavior = "Returns 200 with near-Long.MAX_VALUE random id"
    )
    @Test(groups = "bug")
    public void placeOrder_withEmptyBody_returns400() {
        Order emptyOrder = new OrderBuilder().build();
        api.placeOrder(emptyOrder)
                .then()
                .statusCode(400);
        // Fails: returns 200 with near-Long.MAX_VALUE random id
    }

    // BUG-07
    @Bug(
        id = "BUG-07",
        description = "Non-positive id silently replaced with random huge id",
        expectedBehavior = "POST with id=0 should return 400 or preserve id=0",
        actualBehavior = "Returns 200 with random ~19-digit id, silently discarding client-supplied id"
    )
    @Test(groups = "bug")
    public void placeOrder_withZeroId_honorsIdOrRejects() {
        Order orderWithZeroId = new OrderBuilder()
                .withId(0).withPetId(1).withQuantity(1).withStatus("placed").build();
        api.placeOrder(orderWithZeroId)
                .then()
                .statusCode(400);
        // Fails: returns 200 with random ~19-digit id
    }

    // BUG-08
    @Bug(
        id = "BUG-08",
        description = "Negative quantity accepted and persisted",
        expectedBehavior = "POST with quantity=-5 should return 400",
        actualBehavior = "Returns 200 and stores quantity -5"
    )
    @Test(groups = "bug")
    public void placeOrder_withNegativeQuantity_returns400() {
        Order orderWithNegativeQuantity = new OrderBuilder()
                .withId(5012).withPetId(1).withQuantity(-5).withStatus("placed").build();
        api.placeOrder(orderWithNegativeQuantity)
                .then()
                .statusCode(400);
        // Fails: returns 200 and stores quantity -5
    }

    // BUG-09
    @Bug(
        id = "BUG-09",
        description = "Unknown fields silently accepted without documented lenient behavior",
        expectedBehavior = "POST with unknown fields should return 400 or behavior should be documented",
        actualBehavior = "Returns 200, no schema validation"
    )
    @Test(groups = "bug")
    public void placeOrder_withUnknownFields_returns400() {
        api.placeOrder("{\"id\":5013,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"hacker\":\"<script>alert(1)</script>\"}")
                .then()
                .statusCode(400);
        // Fails: returns 200
    }
}
