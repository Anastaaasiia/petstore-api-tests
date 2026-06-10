package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import com.veeam.petstore.utils.OrderBuilder;
import io.qameta.allure.*;
import io.restassured.response.Response;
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
        ).as(Order.class);
    }

    @AfterMethod
    public void deleteOrder() {
        try { api.deleteOrder(createdOrder.getId()); } catch (Throwable ignored) {}
    }

    // ── Happy path tests ──────────────────────────────────────────────────────

    @Test
    @Story("HP-03: Fetch existing order by id")
    @Severity(SeverityLevel.CRITICAL)
    public void getOrder_existingId_returns200WithFullBody() {
        Response response = api.getOrder(createdOrder.getId());
        Order fetched = response.as(Order.class);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(fetched.getId()).isEqualTo(createdOrder.getId());
        assertThat(fetched.getPetId()).isEqualTo(1L);
        assertThat(fetched.getQuantity()).isEqualTo(2);
        assertThat(fetched.getStatus()).isEqualTo("placed");
    }

    @Test
    @Story("HP-12: Spec max=10 constraint not enforced — id above max returns 200 when order exists")
    @Severity(SeverityLevel.MINOR)
    @Description("Spec says orderId maximum=10, but id>10 that exists returns 200 — constraint not enforced.")
    public void getOrder_withIdAboveMax10_returns200WhenOrderExists() {
        // createdOrder.getId() is always > 10 (generated from 1_000_000+)
        Response response = api.getOrder(createdOrder.getId());

        assertThat(createdOrder.getId()).isGreaterThan(10);
        assertThat(response.statusCode())
                .as("Order with id > max=10 should return 200 when order exists — actual: %d", response.statusCode())
                .isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isEqualTo(createdOrder.getId());
    }

    // ── Bug tests ─────────────────────────────────────────────────────────────

    @Test
    @Story("BUG-01-GET: String id returns 404 with Java stack trace instead of 400")
    @Severity(SeverityLevel.CRITICAL)
    public void getOrder_withStringId_returns400() {
        Response response = api.getOrder("abc");

        assertThat(response.statusCode())
                .as("GET with non-integer id 'abc' — expected 400 (invalid input), actual: %d", response.statusCode())
                .isEqualTo(400);
        assertThat(response.jsonPath().getString("message"))
                .as("Error message must not expose internal Java exception")
                .doesNotContain("NumberFormatException");
        // Fails: returns 404 with java.lang.NumberFormatException in message
    }

    @Test
    @Story("BUG-03a: orderId=0 returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withIdBelowMin1_returns400() {
        Response response = api.getOrder("0");

        assertThat(response.statusCode())
                .as("GET with id=0 (below min=1) — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 404
    }

    @Test
    @Story("BUG-03b: Negative orderId returns 404 instead of 400")
    @Severity(SeverityLevel.NORMAL)
    public void getOrder_withNegativeId_returns400() {
        Response response = api.getOrder("-1");

        assertThat(response.statusCode())
                .as("GET with negative id=-1 — expected 400, actual: %d", response.statusCode())
                .isEqualTo(400);
        // Fails: returns 404
    }
}
