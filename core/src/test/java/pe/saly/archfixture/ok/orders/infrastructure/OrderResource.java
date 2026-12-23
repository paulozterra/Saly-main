package pe.saly.archfixture.ok.orders.infrastructure;

import jakarta.ws.rs.core.Response;
import pe.saly.archfixture.ok.orders.application.port.in.PlaceOrder;

/** Ejemplo correcto: infrastructure usa HTTP y el puerto de entrada propio (sin @Path: no es un recurso real). */
public class OrderResource {
    private final PlaceOrder placeOrder;

    public OrderResource(PlaceOrder placeOrder) {
        this.placeOrder = placeOrder;
    }

    public Response place(String id) {
        return Response.ok(placeOrder.place(id)).build();
    }
}
