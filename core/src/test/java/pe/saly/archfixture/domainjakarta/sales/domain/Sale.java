package pe.saly.archfixture.domainjakarta.sales.domain;

import jakarta.inject.Provider;

/** Malo (domain_sin_quarkus_jakarta_ni_jpa): domain usa Jakarta (CDI). */
public record Sale(Provider<String> name) {}
