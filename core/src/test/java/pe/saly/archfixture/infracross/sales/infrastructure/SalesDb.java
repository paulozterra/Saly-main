package pe.saly.archfixture.infracross.sales.infrastructure;

import pe.saly.archfixture.infracross.stock.infrastructure.StockDb;

/** Malo (infrastructure_...): infrastructure usa infrastructure de otra capacidad. */
public record SalesDb(StockDb stock) {}
