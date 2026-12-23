package pe.saly.core;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/** The app as the deployment checks it: no DB_URL, so the datasource is inactive and nothing migrates. */
public class NoDatabaseProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "quarkus.datasource.jdbc.url", "",
                "quarkus.flyway.migrate-at-start", "false");
    }
}
