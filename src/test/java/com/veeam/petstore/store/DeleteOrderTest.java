package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Store API")
@Feature("Delete Order")
public class DeleteOrderTest {

    private StoreApi api;
    private long lastCreatedId = -1;

    @BeforeClass
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @AfterMethod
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

    // ── Happy path tests ──────────────────────────────────────────────────────

    @Test
    @Story("HP-04: Delete existing order returns 200")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_existingId_returns200() {
        long id = createOrder();
        Response response = api.deleteOrder(id);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("message"))
                .as("Delete response message should contain the deleted order id")
                .isEqualTo(String.valueOf(id));
        lastCreatedId = -1;
    }

    @Test
    @Story("HP-05: Full lifecycle — create, delete, verify gone")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_fullLifecycle_orderIsGoneAfterDelete() {
        long id = createOrder();
        api.deleteOrder(id);
        lastCreatedId = -1;

        Response response = api.getOrder(id);
        assertThat(response.statusCode())
                .as("Order should not exist after deletion — expected 404, actual: %d", response.statusCode())
                .isEqualTo(404);
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-01-DELETE: String id on DELETE returns 404 with stack trace instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_withStringId_returns400() {
        Response response = api.deleteOrder("abc");

        assertThat(response.statusCode())
                .as("DELETE with non-integer id 'abc' — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        assertThat(response.jsonPath().getString("message"))
                .as("Error message must not expose internal Java exception")
                .doesNotContain("NumberFormatException");
        // Fails: returns 404 with NumberFormatException stack trace
    }

    @Test
    @Story("BUG-04: DELETE id=0 returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void deleteOrder_withZeroId_returns400() {
        Response response = api.deleteOrder("0");

        assertThat(response.statusCode())
                .as("DELETE with id=0 (below min=1) — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 404
    }

    @Test
    @Story("BUG-10: DELETE success returns error-shaped envelope")
    @Severity(SeverityLevel.MINOR)
    public void deleteOrder_successResponse_hasCleanShape() {
        long id = createOrder();
        Response response = api.deleteOrder(id);
        lastCreatedId = -1;

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("type"))
                .as("Success response type should not be 'unknown' — same shape as error responses")
                .isNotEqualTo("unknown");
        // Fails: type is "unknown" on success
    }

    @Test
    @Story("BUG-11: Not-found response inconsistent between GET and DELETE")
    @Severity(SeverityLevel.MINOR)
    public void deleteOrder_notFound_responseMatchesGetNotFound() {
        Response response = api.deleteOrder("99999");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.jsonPath().getInt("code"))
                .as("DELETE not-found code should match GET not-found (expected 1) → actual: %d",
                        response.jsonPath().getInt("code"))
                .isEqualTo(1);
        assertThat(response.jsonPath().getString("type"))
                .as("DELETE not-found type should match GET not-found ('error') → actual: '%s'",
                        response.jsonPath().getString("type"))
                .isEqualTo("error");
        assertThat(response.jsonPath().getString("message"))
                .as("DELETE not-found message casing should match GET — expected 'Order not found' → actual: '%s'",
                        response.jsonPath().getString("message"))
                .isEqualTo("Order not found");
        // Fails: code=404, type="unknown", message="Order Not Found"
    }
}
