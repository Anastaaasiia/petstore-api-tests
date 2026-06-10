package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.restassured.response.Response;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.*;

public class GetOrderTest {

    private StoreApi api;
    private long createdId;

    @BeforeClass(alwaysRun = true)
    public void setUpClass() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @BeforeMethod(alwaysRun = true)
    public void createOrder() {
        createdId = ThreadLocalRandom.current().nextLong(1_000_000L, 9_000_000L);
        api.placeOrder(
            new OrderBuilder().withId(createdId).withPetId(1).withQuantity(2).withStatus("placed").build()
        );
    }

    @AfterMethod(alwaysRun = true)
    public void deleteOrder() {
        try { api.deleteOrder(createdId); } catch (Throwable ignored) {}
    }

    // HP-03
    @Test
    public void getOrder_existingId_returns200WithFullBody() {
        api.getOrder(createdId)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) createdId))
                .body("petId", equalTo(1))
                .body("quantity", equalTo(2))
                .body("status", equalTo("placed"));
    }

    // HP-12
    @Test
    public void getOrder_withIdAboveMax10_returns200WhenOrderExists() {
        // createdId is always > 10 (generated from 1_000_000+) — spec max=10 constraint not enforced
        api.getOrder(createdId)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) createdId));
    }

    // BUG-01-GET
    @Bug(
        id = "BUG-01",
        description = "Non-integer path parameter leaks Java stack trace and returns wrong status code",
        expectedBehavior = "GET /store/order/abc should return 400 with sanitized error message",
        actualBehavior = "Returns 404 with java.lang.NumberFormatException exposed in message"
    )
    @Test(groups = "bug")
    public void getOrder_withStringId_returns400() {
        api.getOrder("abc")
                .then()
                .statusCode(400)
                .body("message", not(containsString("NumberFormatException")));
        // Fails: returns 404 with java.lang.NumberFormatException in message
    }

    // BUG-03a
    @Bug(
        id = "BUG-03",
        description = "Out-of-range orderId returns 404 instead of 400",
        expectedBehavior = "GET with id=0 (below spec minimum=1) should return 400",
        actualBehavior = "Returns 404, documented 400 response is unreachable"
    )
    @Test(groups = "bug")
    public void getOrder_withIdBelowMin1_returns400() {
        api.getOrder("0")
                .then()
                .statusCode(400);
        // Fails: returns 404
    }

    // BUG-03b
    @Bug(
        id = "BUG-03",
        description = "Negative orderId returns 404 instead of 400",
        expectedBehavior = "GET with id=-1 should return 400",
        actualBehavior = "Returns 404, minimum constraint not enforced"
    )
    @Test(groups = "bug")
    public void getOrder_withNegativeId_returns400() {
        api.getOrder("-1")
                .then()
                .statusCode(400);
        // Fails: returns 404
    }
}
