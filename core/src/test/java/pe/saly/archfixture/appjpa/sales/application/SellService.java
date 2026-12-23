package pe.saly.archfixture.appjpa.sales.application;

import jakarta.persistence.EntityManager;

/** Malo (application_sin_http_ni_jpa): application usa JPA. */
public record SellService(EntityManager entityManager) {}
