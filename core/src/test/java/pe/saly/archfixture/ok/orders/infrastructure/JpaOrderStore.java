package pe.saly.archfixture.ok.orders.infrastructure;

import jakarta.persistence.EntityManager;
import pe.saly.archfixture.ok.orders.application.port.out.OrderStore;
import pe.saly.archfixture.ok.orders.domain.Order;

/** Ejemplo correcto: infrastructure usa JPA y el puerto de salida propio. */
public class JpaOrderStore implements OrderStore {
    private final EntityManager entityManager;

    public JpaOrderStore(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void save(Order order) {
        entityManager.persist(order);
    }
}
