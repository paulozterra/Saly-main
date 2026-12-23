package pe.saly.archfixture.ok.billing.infrastructure.adapter.out;

import pe.saly.archfixture.ok.billing.application.port.out.OrderSource;
import pe.saly.archfixture.ok.billing.domain.Invoice;
import pe.saly.archfixture.ok.orders.application.port.in.PlaceOrder;
import pe.saly.archfixture.ok.shared.Money;

/** Ejemplo correcto: la excepción, un adaptador de salida hacia el puerto de entrada de orders. */
public class OrdersAdapter implements OrderSource {
    private final PlaceOrder orders;

    public OrdersAdapter(PlaceOrder orders) {
        this.orders = orders;
    }

    @Override
    public Invoice invoiceFor(String orderId) {
        return new Invoice(orders.place(orderId), new Money(0));
    }
}
