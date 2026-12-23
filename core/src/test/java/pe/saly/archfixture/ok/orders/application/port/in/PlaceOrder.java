package pe.saly.archfixture.ok.orders.application.port.in;

/** Ejemplo correcto: puerto de entrada de orders. */
public interface PlaceOrder {
    /** Devuelve el id del pedido: el puerto no expone el domain a otras capacidades. */
    String place(String id);
}
