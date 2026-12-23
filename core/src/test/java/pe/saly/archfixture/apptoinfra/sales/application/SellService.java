package pe.saly.archfixture.apptoinfra.sales.application;

import pe.saly.archfixture.apptoinfra.sales.infrastructure.Db;

/** Malo (application_sin_infrastructure): application usa infrastructure. */
public record SellService(Db db) {}
