package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.listeners.TestLogger;
import io.restassured.RestAssured;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Listeners;

@Listeners(TestLogger.class)
public abstract class BaseTest {

    protected StoreApi api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        RestAssured.config = RestAssuredConfig.config()
                .logConfig(LogConfig.logConfig()
                        .enableLoggingOfRequestAndResponseIfValidationFails());

        api = new StoreApi(EnvConfig.getInstance());
    }
}
