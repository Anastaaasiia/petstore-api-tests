package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class GetInventoryTest {

    private StoreApi api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    // HP-01
    @Test
    public void getInventory_returns200WithStatusMap() {
        api.getInventory()
                .then()
                .statusCode(200)
                .body("$", isA(java.util.Map.class))
                .body("size()", greaterThan(0));
    }

    // BUG-13
    @Bug(
        id = "BUG-13",
        description = "Inventory map contains arbitrary non-status keys",
        expectedBehavior = "GET /store/inventory returns only valid status keys: available, pending, sold",
        actualBehavior = "Returns arbitrary keys like 'totvs', 'Goobie woobie', Cyrillic keys, script-like junk"
    )
    @Test(groups = "bug")
    public void getInventory_shouldReturnOnlyValidStatusKeys() {
        api.getInventory()
                .then()
                .statusCode(200)
                .body("keySet()", containsInAnyOrder("available", "pending", "sold"));
        // Fails: response contains arbitrary keys like "totvs", "Goobie woobie", Cyrillic keys, etc.
    }
}
