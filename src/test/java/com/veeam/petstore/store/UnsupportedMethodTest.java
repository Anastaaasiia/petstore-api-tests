package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class UnsupportedMethodTest extends BaseTest {

    @Test
    public void putStoreOrder_returns405() {
        api.sendRequest("PUT", "/store/order")
                .then()
                .statusCode(405);
    }

    @Test
    public void postStoreInventory_returns405() {
        api.sendRequest("POST", "/store/inventory")
                .then()
                .statusCode(405);
    }
}
