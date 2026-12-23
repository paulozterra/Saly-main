package pe.saly.archfixture.infranotout.sales.infrastructure.web;

import pe.saly.archfixture.infranotout.stock.application.port.in.Reserve;

/** Malo (infrastructure_...): hacia el puerto de entrada de otra, pero no desde un adaptador de salida. */
public record SaleResource(Reserve reserve) {}
