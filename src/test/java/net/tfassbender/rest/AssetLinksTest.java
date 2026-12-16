package net.tfassbender.rest;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

/**
 * Android only opens recipe links in the app if this file is served as JSON, without a redirect.
 */
@QuarkusTest
class AssetLinksTest {

    @Test
    void assetLinks_areServedAsJson() {
        given()
                .redirects().follow(false)
                .when().get("/.well-known/assetlinks.json")
                .then()
                .statusCode(200)
                .contentType(containsString("application/json"))
                .body("[0].target.package_name", equalTo("com.tfassbender.recipes"));
    }
}
