package pe.saly.archfixture.ok.orders.domain;

import pe.saly.archfixture.ok.shared.Money;

/** Ejemplo correcto: domain usa shared y nada más. */
public record Order(String id, Money total) {}
