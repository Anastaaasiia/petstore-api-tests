package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

@Epic("Store API")
@Feature("Delete Order")
public class DeleteOrderTest {

    private StoreApi api;

    @BeforeClass
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    // ── Happy path tests ──────────────────────────────────────────────────────

    @Test
    @Story("HP-04: Delete existing order returns 200")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_existingId_returns200() {
        api.placeOrder(new OrderBuilder().withId(7001).withPetId(1).withQuantity(1).withStatus("placed").build());
        api.deleteOrder(7001);  // asserts 200 internally
    }

    @Test
    @Story("HP-05: Full lifecycle — create, delete, verify gone")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_fullLifecycle_orderIsGoneAfterDelete() {
        api.placeOrder(new OrderBuilder().withId(7002).withPetId(1).withQuantity(1).withStatus("placed").build());
        api.deleteOrder(7002);
        api.getOrderRaw("7002").statusCode(404);
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-01: String id on DELETE returns 404 with stack trace instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteOrder_withStringId_returns400() {
        api.deleteOrderRaw("abc")
                .statusCode(400);
        // Fails: returns 404 with Java NumberFormatException stack trace
    }

    @Test
    @Story("BUG-04: DELETE id=0 returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void deleteOrder_withZeroId_returns400() {
        api.deleteOrderRaw("0")
                .statusCode(400);
        // Fails: returns 404. Spec minimum=1 -- constraint not enforced.
    }

    @Test
    @Story("BUG-10: DELETE success returns error-shaped envelope")
    @Severity(SeverityLevel.MINOR)
    public void deleteOrder_successResponse_hasCleanShape() {
        api.placeOrder(new OrderBuilder().withId(7003).withPetId(1).withQuantity(1).withStatus("placed").build());
        api.deleteOrderRaw("7003")
                .statusCode(200)
                .body("type", Matchers.not("unknown"));
        // Fails: type is "unknown" on success -- same shape as error responses
    }

    @Test
    @Story("BUG-11: Not-found response inconsistent between GET and DELETE")
    @Severity(SeverityLevel.MINOR)
    public void deleteOrder_notFound_responseMatchesGetNotFound() {
        // GET not-found:    {"code":1,   "type":"error",   "message":"Order not found"}
        // DELETE not-found: {"code":404, "type":"unknown", "message":"Order Not Found"}
        api.deleteOrderRaw("99999")
                .statusCode(404)
                .body("code", Matchers.equalTo(1))
                .body("type", Matchers.equalTo("error"))
                .body("message", Matchers.equalTo("Order not found"));
        // Fails: actual is code=404, type="unknown", message="Order Not Found"
    }
}
