package com.veeam.petstore.store;

import com.veeam.petstore.api.StoreApi;
import com.veeam.petstore.config.EnvConfig;
import org.testng.annotations.BeforeClass;

public abstract class BaseTest {

    protected StoreApi api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new StoreApi(EnvConfig.getInstance());
    }
}
