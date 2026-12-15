package br.com.docschema.api.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import jakarta.persistence.Entity;
import jakarta.validation.Valid;
import org.springframework.data.repository.Repository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Regras de arquitetura e segurança verificadas automaticamente. Se uma regra precisar mudar,
 * mude-a aqui de forma explícita (e justifique no PR) — nunca contorne no código.
 */
@AnalyzeClasses(packages = "br.com.docschema.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String BASE = "br.com.docschema.api";

    @ArchTest
    static final ArchRule controllersNaoAcessamRepositorios = noClasses()
            .that().areAnnotatedWith(RestController.class)
            .should().dependOnClassesThat().areAssignableTo(Repository.class)
            .because("controllers falam com serviços; acesso a dados fica na camada de serviço");

    @ArchTest
    static final ArchRule repositoriosSoEmServicos = classes()
            .that().areAssignableTo(Repository.class)
            .should().onlyBeAccessed().byClassesThat(
                    com.tngtech.archunit.base.DescribedPredicate.describe("são @Service ou repositórios",
                            c -> c.isAnnotatedWith(Service.class) || c.isAssignableTo(Repository.class)));

    @ArchTest
    static final ArchRule controllersNaoExpoemEntidades = noClasses()
            .that().areAnnotatedWith(RestController.class)
            .should().dependOnClassesThat().areAnnotatedWith(Entity.class)
            .because("a API expõe DTOs; expor entidades vaza o modelo e abre mass assignment (OWASP API3)");

    @ArchTest
    static final ArchRule endpointsTemAutorizacaoExplicita = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .and().arePublic()
            .and().areMetaAnnotatedWith(RequestMapping.class)
            .should().beAnnotatedWith(PreAuthorize.class)
            .because("todo endpoint declara quem pode acessá-lo (OWASP API5: Broken Function Level Authorization)");

    @ArchTest
    static final ArchRule corposDeRequisicaoSaoValidados = methods()
            .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
            .should(validarCorpoDaRequisicao())
            .because("toda entrada é validada na borda (OWASP ASVS V5)");

    @ArchTest
    static final ArchRule sharedNaoDependeDeFeatures = noClasses()
            .that().resideInAPackage(BASE + ".shared..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE + ".medicamento..")
            .because("shared é reutilizável e não conhece as funcionalidades");

    @ArchTest
    static final ArchRule semCiclosEntrePacotes = slices().matching(BASE + ".(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule semStatementSemBinding = noClasses()
            .should().dependOnClassesThat().haveFullyQualifiedName("java.sql.Statement")
            .because("SQL manual usa sempre parâmetros com bind (PreparedStatement/JdbcClient), contra SQL injection");

    @ArchTest
    static final ArchRule semConexaoManual = noClasses()
            .should().callMethod(javax.sql.DataSource.class, "getConnection")
            .orShould().callMethod("java.sql.DriverManager", "getConnection", "java.lang.String")
            .because("conexões vêm do pool gerenciado pelo Spring (HikariCP); nunca abra conexões à mão");

    @ArchTest
    static final ArchRule semInjecaoPorCampo = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule semSystemOut = GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    @ArchTest
    static final ArchRule semJavaUtilLogging = GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

    @ArchTest
    static final ArchRule semExcecoesGenericas = GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;

    private static ArchCondition<JavaMethod> validarCorpoDaRequisicao() {
        return new ArchCondition<>("anotar @RequestBody com @Valid") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                if (method.getModifiers().contains(JavaModifier.SYNTHETIC)) {
                    return;
                }
                for (JavaParameter parameter : method.getParameters()) {
                    if (parameter.isAnnotatedWith(RequestBody.class) && !parameter.isAnnotatedWith(Valid.class)) {
                        events.add(SimpleConditionEvent.violated(method,
                                method.getFullName() + " recebe @RequestBody sem @Valid"));
                    }
                }
            }
        };
    }
}
