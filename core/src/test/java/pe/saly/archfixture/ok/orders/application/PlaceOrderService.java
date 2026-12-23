package pe.saly.archfixture.ok.orders.application;

import pe.saly.archfixture.ok.orders.application.port.in.PlaceOrder;
import pe.saly.archfixture.ok.orders.application.port.out.OrderStore;
import pe.saly.archfixture.ok.orders.domain.Order;
import pe.saly.archfixture.ok.shared.Money;

/** Ejemplo correcto: application usa domain y sus puertos. */
public class PlaceOrderService implements PlaceOrder {
    private final OrderStore store;

    public PlaceOrderService(OrderStore store) {
        this.store = store;
    }

    @Override
    public String place(String id) {
        Order order = new Order(id, new Money(0));
        store.save(order);
        return order.id();
    }
}
