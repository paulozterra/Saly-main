package pe.saly.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

/** Apply V1, revert it with db/rollback/U1__init.sql, and apply it again. */
@QuarkusTest
class MigrationCycleTest {

    @Inject
    Flyway flyway;

    @Inject
    AgroalDataSource dataSource;

    @Test
    void applyRevertAndApplyAgain() throws Exception {
        // 1. Applied: Flyway migrated at test startup.
        assertEquals("1", flyway.info().current().getVersion().getVersion());
        assertEquals(1L, count("select count(*) from deploy_probe"));
        System.out.println("CYCLE:APPLY:V1:rows=1");

        // 2. Reverted by the rollback script, outside Flyway's location.
        execute(resource("db/rollback/U1__init.sql"));
        assertEquals(0L, count("select count(*) from information_schema.tables where table_name = 'deploy_probe'"));
        assertEquals(0L, count("select count(*) from flyway_schema_history where version = '1'"));
        System.out.println("CYCLE:REVERT:U1:table=absent:history_v1=absent");

        // 3. Applied again: Flyway applies V1 once more and validates.
        assertEquals(1, flyway.migrate().migrationsExecuted);
        flyway.validate();
        assertEquals(1L, count("select count(*) from deploy_probe"));
        assertEquals(1L, count("select count(*) from flyway_schema_history where version = '1' and success"));
        System.out.println("CYCLE:REAPPLY:V1:rows=1:validate=ok");
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = MigrationCycleTest.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("missing " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void execute(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private long count(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }
}
