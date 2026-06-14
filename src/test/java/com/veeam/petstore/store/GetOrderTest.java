package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.utils.OrderBuilder;
import io.restassured.http.ContentType;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.*;

public class GetOrderTest extends BaseTest {

    private long createdId;

    @BeforeMethod(alwaysRun = true)
    public void createOrder() {
        createdId = ThreadLocalRandom.current().nextLong(1_000_000L, 9_000_000L);
        api.postOrder(
            new OrderBuilder().withId(createdId).withPetId(1).withQuantity(2).withStatus("placed").build()
        );
    }

    @AfterMethod(alwaysRun = true)
    public void deleteOrder() {
        try { api.deleteOrder(createdId); } catch (Throwable ignored) {}
    }

    @Test
    public void getOrder_existingId() {
        api.getOrder(createdId)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo((int) createdId))
                .body("petId", equalTo(1))
                .body("quantity", equalTo(2))
                .body("status", equalTo("placed"));
    }

    @Test
    public void getOrder_withIdAboveMax10() {
        api.getOrder(createdId)
                .then()
                .statusCode(200)
                .body("id", equalTo((int) createdId));
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Non-integer path parameter leaks Java stack trace and returns wrong status code",
        expectedBehavior = "GET /store/order/abc should return 400 with sanitized error message",
        actualBehavior = "Returns 404 with java.lang.NumberFormatException exposed in message"
    )
    @Test(groups = "bug")
    public void getOrder_withStringId() {
        api.getOrder("abc")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("message", not(containsString("NumberFormatException")));
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Out-of-range orderId returns 404 instead of 400",
        expectedBehavior = "GET with id=0 (below spec minimum=1) should return 400",
        actualBehavior = "Returns 404, body.code=1 instead of 400"
    )
    @Test(groups = "bug")
    public void getOrder_withIdBelowMin1() {
        api.getOrder("0")
                .then()
                .statusCode(400)
                .body("code", equalTo(400));
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Negative orderId returns 404 instead of 400",
        expectedBehavior = "GET with id=-1 should return 400",
        actualBehavior = "Returns 404, body.code=1 instead of 400"
    )
    @Test(groups = "bug")
    public void getOrder_withNegativeId() {
        api.getOrder("-1")
                .then()
                .statusCode(400)
                .body("code", equalTo(400));
    }
}
