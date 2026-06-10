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

import java.util.concurrent.ThreadLocalRandom;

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
        long id = ThreadLocalRandom.current().nextLong(1_000_000L, 9_000_000L);
        createdOrder = api.placeOrder(
            new OrderBuilder().withId(id).withPetId(1).withQuantity(2).withStatus("placed").build()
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
    @Story("HP-12: Spec max=10 constraint not enforced — id above max returns 200 when order exists")
    @Severity(SeverityLevel.MINOR)
    @Description("Spec says orderId maximum=10, but id>10 that exists returns 200 — constraint is not enforced. Documented-by-behavior.")
    public void getOrder_withIdAboveMax10_returns200WhenOrderExists() {
        // createdOrder.getId() is always > 10 (generated from 1_000_000+)
        assertThat(createdOrder.getId()).isGreaterThan(10);
        Order fetched = api.getOrder(createdOrder.getId());
        assertThat(fetched.getId()).isEqualTo(createdOrder.getId());
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-01-GET: String id on GET returns 404 with stack trace instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void getOrder_withStringId_returns400() {
        api.getOrderRaw("abc")
                .statusCode(400);
        // Fails: returns 404 with java.lang.NumberFormatException stack trace
        // Leaks implementation detail; wrong status code (client error = 400 not 404)
    }

    @Test
    @Story("BUG-03a: orderId=0 returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withIdBelowMin1_returns400() {
        api.getOrderRaw("0")
                .statusCode(400);
        // Fails: returns 404. Spec documents minimum=1 → 400 response. Constraint not enforced.
    }

    @Test
    @Story("BUG-03b: Negative orderId returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withNegativeId_returns400() {
        api.getOrderRaw("-1")
                .statusCode(400);
        // Fails: returns 404
    }
}
