package pe.saly.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Reglas de arquitectura de {@code core}, para cualquier paquete raíz.
 *
 * <p>Convención: cada capacidad de negocio es un paquete {@code <raíz>.<capacidad>} con {@code domain},
 * {@code application} e {@code infrastructure}; lo común va en {@code <raíz>.shared}. Las clases directamente en la
 * raíz (p. ej. {@code InfoResource}) no son de ninguna capacidad. El puerto de entrada de una capacidad está en
 * {@code application.port.in}; un adaptador de salida, en {@code infrastructure.adapter.out}. Ninguna clase del código
 * principal queda fuera de la raíz: las demás reglas solo miran lo que está bajo ella.
 */
public final class CoreArchitecture {

    public static final String SHARED = "shared";

    private CoreArchitecture() {}

    /** Las reglas, en orden, por nombre. */
    public static Map<String, ArchRule> rules(String root) {
        Map<String, ArchRule> rules = new LinkedHashMap<>();
        rules.put(
                "codigo_principal_en_la_raiz",
                classes().should().resideInAPackage(root + "..").as("todo el código principal está bajo " + root));
        rules.put(
                "capacidad_con_sus_tres_capas",
                classes()
                        .that()
                        .resideInAPackage(root + ".*..")
                        .and()
                        .resideOutsideOfPackage(root + "." + SHARED + "..")
                        .should()
                        .resideInAnyPackage(
                                root + ".*.domain..", root + ".*.application..", root + ".*.infrastructure..")
                        .as("una capacidad solo tiene domain, application e infrastructure"));
        rules.put(
                "domain_sin_application_ni_infrastructure",
                noClasses()
                        .that()
                        .resideInAPackage(root + ".*.domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(root + ".*.application..", root + ".*.infrastructure..")
                        .as("domain no depende de application ni de infrastructure"));
        rules.put(
                "domain_sin_quarkus_jakarta_ni_jpa",
                noClasses()
                        .that()
                        .resideInAPackage(root + ".*.domain..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                                "io.quarkus..",
                                "jakarta..",
                                "javax.persistence..",
                                "org.hibernate..",
                                "io.smallrye..",
                                "org.eclipse.microprofile..")
                        .as("domain no depende de Quarkus, Jakarta ni JPA"));
        rules.put(
                "domain_sin_otra_capacidad",
                classes()
                        .that()
                        .resideInAPackage(root + ".*.domain..")
                        .should(notReachAnotherCapability(root, (origin, target) -> false))
                        .as("domain no depende de otra capacidad"));
        rules.put(
                "application_sin_infrastructure",
                noClasses()
                        .that()
                        .resideInAPackage(root + ".*.application..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage(root + ".*.infrastructure..")
                        .as("application no depende de infrastructure"));
        rules.put(
                "application_sin_http_ni_jpa",
                noClasses()
                        .that()
                        .resideInAPackage(root + ".*.application..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                                "jakarta.ws.rs..",
                                "jakarta.servlet..",
                                "io.vertx..",
                                "io.quarkus.vertx.http..",
                                "org.jboss.resteasy..",
                                "jakarta.persistence..",
                                "javax.persistence..",
                                "org.hibernate..")
                        .as("application no depende de HTTP ni de JPA"));
        rules.put(
                "application_sin_otra_capacidad",
                classes()
                        .that()
                        .resideInAPackage(root + ".*.application..")
                        .should(notReachAnotherCapability(root, (origin, target) -> false))
                        .as("application no depende de otra capacidad"));
        rules.put(
                "infrastructure_sin_otra_capacidad_salvo_adaptador_de_salida_a_su_puerto_de_entrada",
                classes()
                        .that()
                        .resideInAPackage(root + ".*.infrastructure..")
                        .should(notReachAnotherCapability(
                                root,
                                (origin, target) -> inLayer(root, origin, "infrastructure.adapter.out")
                                        && inLayer(root, target, "application.port.in")))
                        .as("infrastructure no depende de otra capacidad, salvo un adaptador de salida"
                                + " hacia el puerto de entrada de la otra"));
        rules.put(
                "shared_sin_capacidades",
                classes()
                        .that()
                        .resideInAPackage(root + "." + SHARED + "..")
                        .should(notReachAnotherCapability(root, (origin, target) -> false))
                        .as("shared no depende de ninguna capacidad"));
        return rules;
    }

    /** The capability of a class: the first package under the root ({@code shared} included). */
    static Optional<String> capabilityOf(String root, JavaClass javaClass) {
        String pkg = javaClass.getPackageName();
        if (!pkg.startsWith(root + ".")) {
            return Optional.empty();
        }
        String rest = pkg.substring(root.length() + 1);
        int dot = rest.indexOf('.');
        return Optional.of(dot < 0 ? rest : rest.substring(0, dot));
    }

    private static boolean inLayer(String root, JavaClass javaClass, String layer) {
        return capabilityOf(root, javaClass)
                .map(cap -> {
                    String pkg = javaClass.getPackageName();
                    String base = root + "." + cap + "." + layer;
                    return pkg.equals(base) || pkg.startsWith(base + ".");
                })
                .orElse(false);
    }

    /**
     * No dependency on a class of a capability other than the origin's own; {@code shared} is not a capability
     * for a class outside it, so anyone may use it. {@code allowed} lists the accepted exceptions.
     */
    private static ArchCondition<JavaClass> notReachAnotherCapability(
            String root, BiPredicate<JavaClass, JavaClass> allowed) {
        return new ArchCondition<>("no depender de otra capacidad") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                String own = capabilityOf(root, origin).orElseThrow();
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass().getBaseComponentType();
                    Optional<String> other = capabilityOf(root, target);
                    boolean crossing = other.isPresent()
                            && !other.get().equals(own)
                            && (own.equals(SHARED) || !other.get().equals(SHARED));
                    if (crossing && !allowed.test(origin, target)) {
                        events.add(SimpleConditionEvent.violated(
                                dependency,
                                origin.getName() + " (" + own + ") depende de " + target.getName() + " (" + other.get()
                                        + "): " + dependency.getDescription()));
                    }
                }
            }
        };
    }
}
