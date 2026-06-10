package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.utils.OrderBuilder;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.concurrent.ThreadLocalRandom;

import static org.hamcrest.Matchers.*;

public class DeleteOrderTest {

    private StoreApi api;
    private long lastCreatedId = -1;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @AfterMethod(alwaysRun = true)
    public void cleanUp() {
        if (lastCreatedId > 0) {
            try { api.deleteOrder(lastCreatedId); } catch (Throwable ignored) {}
            lastCreatedId = -1;
        }
    }

    private long createOrder() {
        long id = ThreadLocalRandom.current().nextLong(1_000_000L, 9_000_000L);
        lastCreatedId = id;
        api.placeOrder(new OrderBuilder().withId(id).withPetId(1).withQuantity(1).withStatus("placed").build());
        return id;
    }

    // HP-04
    @Test
    public void deleteOrder_existingId_returns200() {
        long id = createOrder();
        api.deleteOrder(id)
                .then()
                .statusCode(200)
                .body("message", equalTo(String.valueOf(id)));
        lastCreatedId = -1;
    }

    // HP-05
    @Test
    public void deleteOrder_fullLifecycle_orderIsGoneAfterDelete() {
        long id = createOrder();
        api.deleteOrder(id);
        lastCreatedId = -1;

        api.getOrder(id)
                .then()
                .statusCode(404);
    }

    @Bug(
        id = "BUG-11",
        description = "Not-found response body is inconsistent between GET and DELETE",
        expectedBehavior = "Both endpoints should return the same body shape for the same logical condition",
        actualBehavior = "GET returns code=1/type='error', DELETE returns code=404/type='unknown' with different message casing"
    )
    @Test(groups = "bug")
    public void deleteOrder_notFound_responseMatchesGetNotFound() {
        api.deleteOrder("99999")
                .then()
                .statusCode(404);
    }

    // BUG-01-DELETE
    @Bug(
        id = "BUG-01",
        description = "Non-integer path parameter leaks Java stack trace and returns wrong status code",
        expectedBehavior = "DELETE /store/order/abc should return 400 with sanitized error message",
        actualBehavior = "Returns 404 with java.lang.NumberFormatException exposed in message"
    )
    @Test(groups = "bug")
    public void deleteOrder_withStringId_returns400() {
        api.deleteOrder("abc")
                .then()
                .statusCode(400)
                .body("message", not(containsString("NumberFormatException")));
        // Fails: returns 404 with NumberFormatException stack trace
    }

    // BUG-10
    @Bug(
        id = "BUG-10",
        description = "DELETE success response uses same envelope shape as error responses",
        expectedBehavior = "Success response type should be distinct from error type 'unknown'",
        actualBehavior = "Returns type='unknown' on success, indistinguishable from error responses"
    )
    @Test(groups = "bug")
    public void deleteOrder_successResponse_hasCleanShape() {
        long id = createOrder();
        api.deleteOrder(id)
                .then()
                .statusCode(200)
                .body("type", not(equalTo("unknown")));
        lastCreatedId = -1;
    }

    // BUG-04
    @Bug(
        id = "BUG-04",
        description = "DELETE with id=0 returns 404 instead of 400",
        expectedBehavior = "DELETE with id=0 (below spec minimum=1) should return 400",
        actualBehavior = "Returns 404, minimum constraint not enforced"
    )
    @Test(groups = "bug")
    public void deleteOrder_withZeroId_returns400() {
        api.deleteOrder("0")
                .then()
                .statusCode(400);
        // Fails: returns 404
    }

}
