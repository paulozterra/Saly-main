package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Arrays;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;

/** With the test database: Flyway migrated V1 at startup, and only V1 (the rollback is not in its location). */
@QuarkusTest
class DatabaseTest {

    @Inject
    Flyway flyway;

    @Test
    void healthStaysUpAndTheDatabaseGroupIsUp() {
        given().basePath("").when().get("/api/q/health").then().statusCode(200).body("status", equalTo("UP"));
        given().basePath("")
                .when()
                .get("/api/q/health/group/database")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
        System.out.println("HEALTH_WITH_DB:/api/q/health:200:UP");
        System.out.println("HEALTH_WITH_DB:/api/q/health/group/database:200:UP");
    }

    @Test
    void flywaySeesOnlyTheMigrationsNotTheRollback() {
        List<String> scripts =
                Arrays.stream(flyway.info().all()).map(MigrationInfo::getScript).toList();
        System.out.println("FLYWAY_SCRIPTS:" + scripts);
        assertEquals(List.of("db/migration/V1__init.sql"), scripts);
    }
}
