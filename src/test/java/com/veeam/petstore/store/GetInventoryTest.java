package com.veeam.petstore.store;

import com.veeam.petstore.annotations.Bug;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static org.hamcrest.Matchers.*;

public class GetInventoryTest extends BaseTest {


    @Test
    public void getInventory_returns200WithStatusMap() {
        api.getInventory()
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", isA(java.util.Map.class))
                .body("size()", greaterThan(0));
    }

    @Bug(
        jiraLink = "https://jira.example.com/browse/bug-number",
        description = "Inventory map contains random non-status keys",
        expectedBehavior = "GET /store/inventory returns only valid status keys: available, pending, sold",
        actualBehavior = "Returns random keys like 'totvs', 'Goobie woobie', Cyrillic keys, script-like junk"
    )
    @Test(groups = "bug")
    public void getInventory_shouldReturnOnlyValidStatusKeys() {
        api.getInventory()
                .then()
                .statusCode(200)
                .body("keySet()", containsInAnyOrder("available", "pending", "sold"));
    }
}
