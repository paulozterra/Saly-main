package pe.saly.archfixture.infraoutnotport.sales.infrastructure.adapter.out;

import pe.saly.archfixture.infraoutnotport.stock.domain.Item;

/** Malo (infrastructure_...): adaptador de salida, pero hacia el domain de otra, no a su puerto de entrada. */
public record StockAdapter(Item item) {}
