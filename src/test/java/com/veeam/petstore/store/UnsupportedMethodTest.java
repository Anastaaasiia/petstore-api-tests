package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import io.qameta.allure.*;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

@Epic("Store API")
@Feature("Unsupported Methods")
public class UnsupportedMethodTest {

    private StoreApi api;

    @BeforeClass
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }

    @Test
    @Story("HP-09: PUT /store/order returns 405")
    @Severity(SeverityLevel.NORMAL)
    public void putStoreOrder_returns405() {
        api.sendRequest("PUT", "/store/order").statusCode(405);
    }

    @Test
    @Story("HP-09: POST /store/inventory returns 405")
    @Severity(SeverityLevel.NORMAL)
    public void postStoreInventory_returns405() {
        api.sendRequest("POST", "/store/inventory").statusCode(405);
    }

    @Test
    @Story("BUG-12: 405 response missing message field")
    @Severity(SeverityLevel.MINOR)
    public void unsupportedMethod_405Response_includesMessageField() {
        api.sendRequest("PUT", "/store/order")
                .statusCode(405)
                .body("message", Matchers.notNullValue());
        // Fails: {"code":405,"type":"unknown"} -- no "message" field
    }
}
