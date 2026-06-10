package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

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
        Response response = api.sendRequest("PUT", "/store/order");
        assertThat(response.statusCode()).isEqualTo(405);
    }

    @Test
    @Story("HP-09: POST /store/inventory returns 405")
    @Severity(SeverityLevel.NORMAL)
    public void postStoreInventory_returns405() {
        Response response = api.sendRequest("POST", "/store/inventory");
        assertThat(response.statusCode()).isEqualTo(405);
    }

    @Test
    @Story("BUG-12: 405 response missing message field")
    @Severity(SeverityLevel.MINOR)
    public void unsupportedMethod_405Response_includesMessageField() {
        Response response = api.sendRequest("PUT", "/store/order");

        assertThat(response.statusCode()).isEqualTo(405);
        assertThat(response.jsonPath().getString("message"))
                .as("405 response should include a message field — actual body: %s", response.body().asString())
                .isNotNull();
        // Fails: {"code":405,"type":"unknown"} — message field absent
    }
}
