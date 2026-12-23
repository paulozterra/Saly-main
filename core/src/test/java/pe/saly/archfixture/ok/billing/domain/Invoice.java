package pe.saly.archfixture.ok.billing.domain;

import pe.saly.archfixture.ok.shared.Money;

/** Ejemplo correcto: domain de billing. */
public record Invoice(String orderId, Money amount) {}
