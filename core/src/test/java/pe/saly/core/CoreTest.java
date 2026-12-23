package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class CoreTest {

    @Test
    void healthIsUnderApi() {
        given().basePath("").when().get("/api/q/health")
                .then().statusCode(200).body("status", equalTo("UP"));
    }

    @Test
    void healthIsNotAtTheRoot() {
        given().basePath("").when().get("/q/health").then().statusCode(404);
    }

    @Test
    void infoNamesTheService() {
        given().basePath("").when().get("/api/info")
                .then().statusCode(200).body("service", equalTo("core"));
    }
}
