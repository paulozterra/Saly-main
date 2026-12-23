package pe.saly.archfixture.ok.orders.application.port.out;

import pe.saly.archfixture.ok.orders.domain.Order;

/** Ejemplo correcto: puerto de salida de orders. */
public interface OrderStore {
    void save(Order order);
}
