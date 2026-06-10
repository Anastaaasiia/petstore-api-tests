package com.veeam.petstore.api;

import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public class StoreApi {

    private final RequestSpecification requestSpec;

    public StoreApi(EnvConfig config) {
        requestSpec = new RequestSpecBuilder()
                .setBaseUri(config.getBaseUrl())
                .addHeader("api_key", config.getApiKey())
                .setContentType(ContentType.JSON)
                .addHeader("Accept", "application/json")
                .build();
    }

    public Response getInventory() {
        return given().spec(requestSpec)
                .when().get("/store/inventory");
    }

    public Response placeOrder(Order order) {
        return given().spec(requestSpec)
                .body(order)
                .when().post("/store/order");
    }

    public Response placeOrder(String rawJsonBody) {
        return given().spec(requestSpec)
                .body(rawJsonBody)
                .when().post("/store/order");
    }

    public Response getOrder(long id) {
        return getOrder(String.valueOf(id));
    }

    public Response getOrder(String id) {
        return given().spec(requestSpec)
                .when().get("/store/order/" + id);
    }

    public Response deleteOrder(long id) {
        return deleteOrder(String.valueOf(id));
    }

    public Response deleteOrder(String id) {
        return given().spec(requestSpec)
                .when().delete("/store/order/" + id);
    }

    public Response sendRequest(String method, String path) {
        return given().spec(requestSpec)
                .when().request(method, path);
    }
}
