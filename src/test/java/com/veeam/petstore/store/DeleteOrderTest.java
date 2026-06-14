package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.utils.OrderBuilder;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.*;

public class DeleteOrderTest extends BaseTest {

    private long createOrder() {
        long id = ThreadLocalRandom.current().nextLong(1_000_000L, 9_000_000L);
        api.postOrder(new OrderBuilder()
                .withId(id).withPetId(1).withQuantity(1).withStatus("placed").build());
        return id;
    }

    @Test
    public void deleteOrder_existingId() {
        long id = createOrder();
        api.deleteOrder(id)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("message", equalTo(String.valueOf(id)));
    }

    @Test
    public void deleteOrder_orderIsGoneAfterDelete() {
        long id = createOrder();
        api.deleteOrder(id).then().statusCode(200);

        api.getOrder(id)
                .then()
                .statusCode(404);
    }

    @Test(groups = "bug")
    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "String path parameter leaks Java stack trace and returns wrong status code",
        expectedBehavior = "DELETE with String path param should return 400 with sanitized error message",
        actualBehavior = "Returns 404 with java.lang.NumberFormatException exposed in message"
    )
    public void deleteOrder_withStringId() {
        api.deleteOrder("abc")
                .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("message", not(containsString("NumberFormatException")));
    }

    @Test(groups = "bug")
    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "DELETE with id=0 returns 404 instead of 400",
        expectedBehavior = "DELETE with id=0 (below spec minimum=1) should return 400",
        actualBehavior = "Returns 404"
    )
    public void deleteOrder_withZeroId() {
        api.deleteOrder("0")
                .then()
                .statusCode(400);
    }

    @Test(groups = "bug")
    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Success deletion should not return type 'unknown'",
        expectedBehavior = "Success deletion should not return type 'unknown'",
        actualBehavior = "Success deletion should return type 'unknown'"
    )
    public void deleteOrder_successResponse() {
        long id = createOrder();
        api.deleteOrder(id)
                .then()
                .statusCode(200)
                .body("type", not(equalTo("unknown")));
    }
}
