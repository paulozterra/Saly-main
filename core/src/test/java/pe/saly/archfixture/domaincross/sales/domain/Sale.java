package pe.saly.archfixture.domaincross.sales.domain;

import pe.saly.archfixture.domaincross.stock.domain.Item;

/** Malo (domain_sin_otra_capacidad): domain de sales usa domain de stock. */
public record Sale(Item item) {}
