package com.ecommerce.order.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * DDD 4계층의 의존성 규칙을 테스트로 고정한다. 규칙을 어기는 import 가 생기면 빌드가 실패한다.
 *
 * | 계층           | 알면 안 되는 것                 |
 * | presentation   | 비즈니스 규칙, JPA              |
 * | application    | HTTP, 구체적인 저장 기술        |
 * | domain         | Spring MVC, Kafka, HTTP         |
 * | infrastructure | (모든 계층의 인터페이스를 구현) |
 *
 * 의존성은 항상 바깥에서 안쪽(domain)을 향한다. infrastructure 는 domain / application 의 포트를 구현(DIP)할 뿐,
 * 다른 계층이 infrastructure 를 직접 참조하지 않는다.
 */
@AnalyzeClasses(packages = "com.ecommerce.order", importOptions = ImportOption.DoNotIncludeTests.class)
class LayeredArchitectureTest {

    private static final String PRESENTATION = "..order.presentation..";
    private static final String APPLICATION = "..order.application..";
    private static final String DOMAIN = "..order.domain..";
    private static final String INFRASTRUCTURE = "..order.infrastructure..";

    @ArchTest
    static final ArchRule layerDependencies = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Presentation").definedBy(PRESENTATION)
            .layer("Application").definedBy(APPLICATION)
            .layer("Domain").definedBy(DOMAIN)
            .layer("Infrastructure").definedBy(INFRASTRUCTURE)
            .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
            .whereLayer("Infrastructure").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Presentation", "Infrastructure")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Presentation", "Application", "Infrastructure");

    @ArchTest
    static final ArchRule domainDoesNotKnowWebOrMessaging = noClasses().that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework.web..", "org.springframework.http..", "org.springframework.kafka..",
                    "jakarta.servlet..");

    @ArchTest
    static final ArchRule applicationDoesNotKnowHttpOrStorage = noClasses().that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework.web..", "org.springframework.http..", "jakarta.servlet..",
                    "jakarta.persistence..", "org.springframework.data..");

    @ArchTest
    static final ArchRule presentationDoesNotKnowJpa = noClasses().that().resideInAPackage(PRESENTATION)
            .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..", "org.springframework.data..");
}
