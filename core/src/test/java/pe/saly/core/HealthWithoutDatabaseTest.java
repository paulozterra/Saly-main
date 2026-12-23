package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

/** Without a database, /api/q/health stays 200 (the deployment needs it); only the database group is DOWN. */
@QuarkusTest
@TestProfile(NoDatabaseProfile.class)
class HealthWithoutDatabaseTest {

    @Test
    void healthIsUpWithoutADatabase() {
        given().basePath("").when().get("/api/q/health").then().statusCode(200).body("status", equalTo("UP"));
        given().basePath("")
                .when()
                .get("/api/q/health/group/database")
                .then()
                .statusCode(503)
                .body("status", equalTo("DOWN"));
        given().basePath("").when().get("/api/info").then().statusCode(200).body("service", equalTo("core"));
        System.out.println("HEALTH_WITHOUT_DB:/api/q/health:200:UP");
        System.out.println("HEALTH_WITHOUT_DB:/api/q/health/group/database:503:DOWN");
    }
}
