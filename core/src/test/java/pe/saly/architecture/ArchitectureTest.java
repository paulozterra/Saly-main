package pe.saly.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import pe.saly.core.InfoResource;

/**
 * Las reglas de {@link CoreArchitecture}, probadas con clases de ejemplo que viven solo en las pruebas
 * ({@code pe.saly.archfixture}), y aplicadas al código principal de {@code core}.
 */
class ArchitectureTest {

    private static final String FIXTURES = "pe.saly.archfixture";
    private static final String CORE = "pe.saly.core";

    /** Each bad case breaks exactly one rule. */
    static Stream<Arguments> badCases() {
        return Stream.of(
                Arguments.of("outside", "codigo_principal_en_la_raiz"),
                Arguments.of("layers", "capacidad_con_sus_tres_capas"),
                Arguments.of("domaintoapp", "domain_sin_application_ni_infrastructure"),
                Arguments.of("domainquarkus", "domain_sin_quarkus_jakarta_ni_jpa"),
                Arguments.of("domainjakarta", "domain_sin_quarkus_jakarta_ni_jpa"),
                Arguments.of("domainjpa", "domain_sin_quarkus_jakarta_ni_jpa"),
                Arguments.of("domaincross", "domain_sin_otra_capacidad"),
                Arguments.of("apptoinfra", "application_sin_infrastructure"),
                Arguments.of("apphttp", "application_sin_http_ni_jpa"),
                Arguments.of("appjpa", "application_sin_http_ni_jpa"),
                Arguments.of("appcross", "application_sin_otra_capacidad"),
                Arguments.of(
                        "infracross",
                        "infrastructure_sin_otra_capacidad_salvo_adaptador_de_salida_a_su_puerto_de_entrada"),
                Arguments.of(
                        "infraoutnotport",
                        "infrastructure_sin_otra_capacidad_salvo_adaptador_de_salida_a_su_puerto_de_entrada"),
                Arguments.of(
                        "infranotout",
                        "infrastructure_sin_otra_capacidad_salvo_adaptador_de_salida_a_su_puerto_de_entrada"),
                Arguments.of("sharedcap", "shared_sin_capacidades"));
    }

    /**
     * The root of each example: its own package, except {@code outside}, whose root is {@code outside.core} so that
     * one of its classes is outside it.
     */
    private static final Map<String, String> ROOT_SUFFIX = Map.of("outside", ".core");

    private static String root(String name) {
        return FIXTURES + "." + name + ROOT_SUFFIX.getOrDefault(name, "");
    }

    private static JavaClasses fixture(String name) {
        return new ClassFileImporter().importPackages(FIXTURES + "." + name);
    }

    /** Every class compiled from src/main/java, whatever its package (not only those under the root). */
    static JavaClasses mainCode() throws URISyntaxException {
        Path classes = Path.of(InfoResource.class
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPath(classes);
    }

    @Test
    void theCorrectExamplePassesEveryRuleAndEveryRuleFindsClasses() {
        String root = FIXTURES + ".ok";
        JavaClasses classes = fixture("ok");
        for (Map.Entry<String, ArchRule> rule : CoreArchitecture.rules(root).entrySet()) {
            // allowEmptyShould(false): a rule that finds no class fails here, it never passes by default.
            EvaluationResult result = rule.getValue().allowEmptyShould(false).evaluate(classes);
            System.out.println("ARCH_GOOD:" + rule.getKey() + ":" + (result.hasViolation() ? "FAIL" : "PASS"));
            assertFalse(result.hasViolation(), rule.getKey() + " " + result.getFailureReport());
        }
    }

    @ParameterizedTest(name = "{0} rompe {1}")
    @MethodSource("badCases")
    void eachBadExampleFailsItsRuleOnly(String name, String expectedRule) {
        String root = root(name);
        JavaClasses classes = fixture(name);
        Map<String, ArchRule> rules = CoreArchitecture.rules(root);
        Set<String> failed = new TreeSet<>();
        for (Map.Entry<String, ArchRule> rule : rules.entrySet()) {
            boolean target = rule.getKey().equals(expectedRule);
            EvaluationResult result = rule.getValue().allowEmptyShould(!target).evaluate(classes);
            if (result.hasViolation()) {
                failed.add(rule.getKey());
                if (target) {
                    String first = result.getFailureReport().getDetails().get(0);
                    System.out.println("ARCH_BAD:" + expectedRule + ":" + name + ":FAILS_AS_EXPECTED:" + first);
                }
            }
        }
        assertTrue(rules.containsKey(expectedRule), expectedRule);
        assertEquals(Set.of(expectedRule), failed, name);
    }

    @Test
    void everyRuleHasAGoodAndABadCase() {
        Set<String> withBad = new TreeSet<>();
        badCases().forEach(args -> withBad.add((String) args.get()[1]));
        assertEquals(new TreeSet<>(CoreArchitecture.rules(FIXTURES + ".ok").keySet()), withBad);
    }

    @Test
    void theCoreMainCodeFollowsTheRules() throws URISyntaxException {
        // All of the main code, so that a class outside pe.saly.core is seen (and fails codigo_principal_en_la_raiz).
        JavaClasses classes = mainCode();
        assertFalse(classes.isEmpty());
        assertTrue(classes.contain(InfoResource.class));
        for (Map.Entry<String, ArchRule> rule : CoreArchitecture.rules(CORE).entrySet()) {
            // There are no capabilities yet: here an empty rule is allowed (the fixtures prove each rule).
            EvaluationResult result = rule.getValue().allowEmptyShould(true).evaluate(classes);
            System.out.println("ARCH_CORE:" + rule.getKey() + ":" + (result.hasViolation() ? "FAIL" : "PASS"));
            assertFalse(result.hasViolation(), rule.getKey() + " " + result.getFailureReport());
        }
    }
}
