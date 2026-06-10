package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import io.qameta.allure.*;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Store API")
@Feature("Inventory")
public class InventoryTest {

    private StoreApi api;

    @BeforeClass
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @Test
    @Story("HP-01: Get inventory")
    @Severity(SeverityLevel.CRITICAL)
    @Description("GET /store/inventory returns 200 with a JSON map of status -> quantity")
    public void getInventory_returns200WithStatusMap() {
        Map<String, Integer> inventory = api.getInventory();

        assertThat(inventory).isNotNull();
        assertThat(inventory).isNotEmpty();
        inventory.values().forEach(qty ->
            assertThat(qty).as("All quantities should be non-negative integers").isGreaterThanOrEqualTo(0)
        );
    }

    @Test
    @Story("BUG-13: Inventory polluted with arbitrary keys")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /store/inventory should return only valid status keys: available, pending, sold")
    public void getInventory_shouldReturnOnlyValidStatusKeys() {
        Map<String, Integer> inventory = api.getInventory();

        assertThat(inventory.keySet())
            .as("Inventory map should only contain valid status keys: available, pending, sold")
            .containsOnly("available", "pending", "sold");
        // Fails: response contains keys like "totvs", "string", "sold " (trailing space),
        // "Goobie woobie", Cyrillic keys, script-like junk — shared sandbox pollution + no key validation
    }
}
