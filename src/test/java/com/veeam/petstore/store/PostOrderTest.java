package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class PostOrderTest extends BaseTest {

    @Test
    public void postOrder_withAllValidFields() {
        Order request = new OrderBuilder()
                .withId(5001).withPetId(1).withQuantity(2)
                .withShipDate("2026-06-10T10:00:00.000Z")
                .withStatus("placed").withComplete(true)
                .build();
        try {
            api.postOrder(request)
                    .then()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body("id", equalTo(5001))
                    .body("petId", equalTo(1))
                    .body("quantity", equalTo(2))
                    .body("status", equalTo("placed"))
                    .body("complete", equalTo(true));
        } finally {
            try { api.deleteOrder(5001L); } catch (Throwable ignored) {}
        }
    }

    @Test
    public void postOrder_persistsExactId() {
        Order request = new OrderBuilder()
                .withId(5002).withPetId(1).withQuantity(1).withStatus("placed")
                .build();
        try {
            api.postOrder(request)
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

    @Test
    public void postOrder_sameIdTwice_rewriteValues() {
        try {
            api.postOrder(new OrderBuilder()
                    .withId(5003)
                    .withPetId(111)
                    .withQuantity(1)
                    .withStatus("placed")
                    .build())
                    .then()
                    .statusCode(200);

            api.postOrder(new OrderBuilder()
                    .withId(5003)
                    .withPetId(222)
                    .withQuantity(9)
                    .withStatus("delivered")
                    .build())
                    .then()
                    .statusCode(200);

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

    @Test
    public void postOrder_withXmlAcceptHeader() {
        try {
            io.restassured.builder.RequestSpecBuilder specBuilder = new io.restassured.builder.RequestSpecBuilder()
                    .setBaseUri(EnvConfig.getInstance().getBaseUrl())
                    .addHeader("api_key", EnvConfig.getInstance().getApiKey())
                    .setContentType(io.restassured.http.ContentType.JSON)
                    .addHeader("Accept", "application/xml");

            Order request = new OrderBuilder()
                    .withId(5004).withPetId(1).withQuantity(1)
                    .withStatus("placed").withComplete(false)
                    .build();

            io.restassured.RestAssured.given()
                    .spec(specBuilder.build())
                    .body(request)
                    .when().post("/store/order")
                    .then()
                    .statusCode(200)
                    .contentType(containsString("application/xml"));
        } finally {
            try { api.deleteOrder(5004L); } catch (Throwable ignored) {}
        }
    }

    @Test
    public void postOrder_withOnlyRequiredFields() {
        Order request = new OrderBuilder().withId(5005).withPetId(1).build();
        try {
            api.postOrder(request)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(5005));
        } finally {
            try { api.deleteOrder(5005L); } catch (Throwable ignored) {}
        }
    }

    @Test
    public void postOrder_withApprovedStatus() {
        Order request = new OrderBuilder().withId(5006).withPetId(1).withStatus("approved").build();
        try {
            api.postOrder(request)
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("approved"));
        } finally {
            try { api.deleteOrder(5006L); } catch (Throwable ignored) {}
        }
    }

    @Test
    public void postOrder_withDeliveredStatus() {
        Order request = new OrderBuilder().withId(5007).withPetId(1).withStatus("delivered").build();
        try {
            api.postOrder(request)
                    .then()
                    .statusCode(200)
                    .body("status", equalTo("delivered"));
        } finally {
            try { api.deleteOrder(5007L); } catch (Throwable ignored) {}
        }
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Wrong-typed request body causes 500 instead of 400",
        expectedBehavior = "POST with quantity:'five' should return 400 Invalid Order",
        actualBehavior = "Returns 500 with 'something bad happened', leaking that it is a server fault"
    )
    @Test(groups = "bug")
    public void postOrder_withQuantityAsAString() {
        api.postOrder("{\"id\":5010,\"petId\":1,\"quantity\":\"five\",\"status\":\"placed\"}")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("message", not(containsString("Exception")));
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Invalid status value accepted and persisted",
        expectedBehavior = "POST with status='BANANA' should return 400",
        actualBehavior = "Returns 200 and persists status 'BANANA'"
    )
    @Test(groups = "bug")
    public void postOrder_withInvalidStatus() {
        Order orderWithInvalidStatus = new OrderBuilder()
                .withId(5011).withPetId(1).withQuantity(1).withStatus("BANANA").build();
        api.postOrder(orderWithInvalidStatus)
                .then()
                .statusCode(400);
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Empty request body accepted and assigned garbage id",
        expectedBehavior = "POST with empty body should return 400",
        actualBehavior = "Returns 200 with random id"
    )
    @Test(groups = "bug")
    public void postOrder_withEmptyBody() {
        Order emptyOrder = new OrderBuilder().build();
        api.postOrder(emptyOrder)
                .then()
                .statusCode(400);
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Zero id replaced with random id",
        expectedBehavior = "POST with id=0 should return 400 or preserve id=0",
        actualBehavior = "Returns 200 with random ~19-digit id"
    )
    @Test(groups = "bug")
    public void postOrder_withZeroId() {
        Order orderWithZeroId = new OrderBuilder()
                .withId(0).withPetId(1).withQuantity(1).withStatus("placed").build();
        api.postOrder(orderWithZeroId)
                .then()
                .statusCode(400);
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Negative quantity accepted and persisted",
        expectedBehavior = "POST with quantity=-5 should return 400",
        actualBehavior = "Returns 200 and stores quantity -5"
    )
    @Test(groups = "bug")
    public void postOrder_withNegativeQuantity() {
        Order orderWithNegativeQuantity = new OrderBuilder()
                .withId(5012).withPetId(1).withQuantity(-5).withStatus("placed").build();
        api.postOrder(orderWithNegativeQuantity)
                .then()
                .statusCode(400);
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Unknown fields silently accepted",
        expectedBehavior = "POST with unknown fields should return 400",
        actualBehavior = "Returns 200, no schema validation"
    )
    @Test(groups = "bug")
    public void postOrder_withUnknownFields() {
        api.postOrder("{\"id\":5013,\"petId\":1,\"quantity\":1,\"status\":\"placed\",\"hacker\":\"<script>alert(1)</script>\"}")
                .then()
                .statusCode(400);
    }
}
