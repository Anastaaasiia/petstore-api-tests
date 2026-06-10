package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class UnsupportedMethodTest {

    private StoreApi api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    // HP-09
    @Test
    public void putStoreOrder_returns405() {
        api.sendRequest("PUT", "/store/order")
                .then()
                .statusCode(405);
    }

    // HP-09
    @Test
    public void postStoreInventory_returns405() {
        api.sendRequest("POST", "/store/inventory")
                .then()
                .statusCode(405);
    }

    // BUG-12
    @Bug(
        id = "BUG-12",
        description = "405 response body missing message field",
        expectedBehavior = "405 response should include a message field like other error responses",
        actualBehavior = "Returns {code:405, type:'unknown'} with no message field"
    )
    @Test(groups = "bug")
    public void unsupportedMethod_405Response_includesMessageField() {
        api.sendRequest("PUT", "/store/order")
                .then()
                .statusCode(405)
                .body("message", notNullValue());
        // Fails: {"code":405,"type":"unknown"} — message field absent
    }
}
