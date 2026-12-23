package pe.saly.core;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The contract the app publishes: exactly the operations the code has, today only GET /api/info. */
@QuarkusTest
class OpenApiContractTest {

    @Test
    void theContractHasOnlyTheInfoOperation() {
        Map<String, Map<String, Object>> paths = given().basePath("")
                .queryParam("format", "json")
                .when()
                .get("/api/q/openapi")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("paths");
        System.out.println(
                "OPENAPI_PATHS:" + paths.keySet() + ":" + paths.get("/api/info").keySet());
        assertEquals(List.of("/api/info"), List.copyOf(paths.keySet()));
        assertEquals(List.of("get"), List.copyOf(paths.get("/api/info").keySet()));
    }
}
