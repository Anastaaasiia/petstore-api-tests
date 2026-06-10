package com.veeam.petstore.api;

import com.veeam.petstore.config.EnvConfig;
import com.veeam.petstore.dto.Order;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.common.mapper.TypeRef;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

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

    // -- Happy path methods (assert 200, return typed result) --

    public Map<String, Integer> getInventory() {
        return given().spec(requestSpec)
                .when().get("/store/inventory")
                .then().statusCode(200)
                .extract().as(new TypeRef<Map<String, Integer>>() {});
    }

    public Order placeOrder(Order order) {
        return given().spec(requestSpec)
                .body(order)
                .when().post("/store/order")
                .then().statusCode(200)
                .extract().as(Order.class);
    }

    public Order getOrder(long id) {
        return given().spec(requestSpec)
                .when().get("/store/order/" + id)
                .then().statusCode(200)
                .extract().as(Order.class);
    }

    public void deleteOrder(long id) {
        given().spec(requestSpec)
                .when().delete("/store/order/" + id)
                .then().statusCode(200);
    }

    // -- Raw methods (no status assertion, used by bug tests) --

    public ValidatableResponse getInventoryRaw() {
        return given().spec(requestSpec)
                .when().get("/store/inventory")
                .then();
    }

    public ValidatableResponse placeOrderRaw(String jsonBody) {
        return given().spec(requestSpec)
                .body(jsonBody)
                .when().post("/store/order")
                .then();
    }

    public ValidatableResponse getOrderRaw(String idAsString) {
        return given().spec(requestSpec)
                .when().get("/store/order/" + idAsString)
                .then();
    }

    public ValidatableResponse deleteOrderRaw(String idAsString) {
        return given().spec(requestSpec)
                .when().delete("/store/order/" + idAsString)
                .then();
    }

    public ValidatableResponse sendRequest(String method, String path) {
        return given().spec(requestSpec)
                .when().request(method, path)
                .then();
    }
}
