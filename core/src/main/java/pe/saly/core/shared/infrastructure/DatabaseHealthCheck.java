package pe.saly.core.shared.infrastructure;

import io.agroal.api.AgroalDataSource;
import io.quarkus.arc.InjectableInstance;
import io.smallrye.health.api.HealthGroup;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.Connection;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;

/**
 * Estado de la base, solo en {@code /api/q/health/group/database}.
 *
 * <p>No entra en {@code /api/q/health}: el despliegue revisa esa salud sin base de datos y debe recibir 200. Sin
 * {@code DB_URL} la base queda inactiva y este grupo responde DOWN.
 */
@HealthGroup("database")
@ApplicationScoped
public class DatabaseHealthCheck implements HealthCheck {

    private static final int TIMEOUT_SECONDS = 2;

    private final InjectableInstance<AgroalDataSource> dataSource;

    DatabaseHealthCheck(InjectableInstance<AgroalDataSource> dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public HealthCheckResponse call() {
        var response = HealthCheckResponse.named("database");
        if (!dataSource.getHandle().getBean().isActive()) {
            return response.down().withData("reason", "inactive").build();
        }
        try (Connection connection = dataSource.get().getConnection()) {
            return connection.isValid(TIMEOUT_SECONDS)
                    ? response.up().build()
                    : response.down().withData("reason", "invalid").build();
        } catch (Exception e) {
            return response.down()
                    .withData("reason", e.getClass().getSimpleName())
                    .build();
        }
    }
}
