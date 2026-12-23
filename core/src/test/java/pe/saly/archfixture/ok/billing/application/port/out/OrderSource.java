package pe.saly.archfixture.ok.billing.application.port.out;

import pe.saly.archfixture.ok.billing.domain.Invoice;

/** Ejemplo correcto: billing pide pedidos por su propio puerto de salida. */
public interface OrderSource {
    Invoice invoiceFor(String orderId);
}
