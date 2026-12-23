package pe.saly.archfixture.appcross.sales.application;

import pe.saly.archfixture.appcross.stock.application.port.in.Reserve;

/** Malo (application_sin_otra_capacidad): application usa hasta el puerto de entrada de otra. */
public record SellService(Reserve reserve) {}
