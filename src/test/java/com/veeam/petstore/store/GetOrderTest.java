package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Store API")
@Feature("Get Order")
public class GetOrderTest {

    private StoreApi api;
    private Order createdOrder;

    @BeforeClass
    public void setUpClass() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @BeforeMethod
    public void createOrder() {
        createdOrder = api.placeOrder(
            new OrderBuilder().withId(6001).withPetId(1).withQuantity(2).withStatus("placed").build()
        );
    }

    @AfterMethod
    public void deleteOrder() {
        try { api.deleteOrder(createdOrder.getId()); } catch (Exception ignored) {}
    }

    // ── Happy path tests ──────────────────────────────────────────────────────

    @Test
    @Story("HP-03: Fetch existing order by id")
    @Severity(SeverityLevel.CRITICAL)
    public void getOrder_existingId_returns200WithFullBody() {
        Order fetched = api.getOrder(createdOrder.getId());

        assertThat(fetched.getId()).isEqualTo(createdOrder.getId());
        assertThat(fetched.getPetId()).isEqualTo(1);
        assertThat(fetched.getQuantity()).isEqualTo(2);
        assertThat(fetched.getStatus()).isEqualTo("placed");
    }

    @Test
    @Story("HP-12: Get order with id > max=10 (constraint not enforced)")
    @Severity(SeverityLevel.MINOR)
    public void getOrder_withIdAboveMax10_returns200WhenOrderExists() {
        // Spec says orderId max=10, but id=6001 exists and returns 200 — constraint not enforced
        Order fetched = api.getOrder(6001);
        assertThat(fetched.getId()).isEqualTo(6001);
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-01: String id returns 404 with Java stack trace instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void getOrder_withStringId_returns400() {
        api.getOrderRaw("abc")
                .statusCode(400);
        // Fails: returns 404 with java.lang.NumberFormatException stack trace
        // Leaks implementation detail; wrong status code (client error = 400 not 404)
    }

    @Test
    @Story("BUG-03: Out-of-range orderId returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withIdBelowMin1_returns400() {
        api.getOrderRaw("0")
                .statusCode(400);
        // Fails: returns 404. Spec documents minimum=1, maximum=10 -> 400 response.
        // The 400 path is unreachable -- constraint not enforced at all.
    }

    @Test
    @Story("BUG-03: Negative orderId returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withNegativeId_returns400() {
        api.getOrderRaw("-1")
                .statusCode(400);
        // Fails: returns 404
    }
}
