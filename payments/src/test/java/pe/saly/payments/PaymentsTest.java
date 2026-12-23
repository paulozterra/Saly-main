package pe.saly.payments;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class PaymentsTest {

    @Test
    void healthIsAtTheRoot() {
        given().when().get("/q/health").then().statusCode(200).body("status", equalTo("UP"));
    }
}
