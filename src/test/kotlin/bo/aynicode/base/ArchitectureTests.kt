package bo.aynicode.base

import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.domain.JavaMethod
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods
import com.tngtech.archunit.library.Architectures.onionArchitecture
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.RestController
import jakarta.transaction.Transactional as JakartaTransactional

// Register every new adapter package here so adapters cannot depend on each other
private val ADAPTERS = mapOf("web" to "..adapter.in.web..", "persistence" to "..adapter.out.persistence..")

private val notExposeDomainTypes = object : ArchCondition<JavaMethod>("not expose domain types") {
	override fun check(method: JavaMethod, events: ConditionEvents) = method.returnType.allInvolvedRawTypes
		.filter(resideInAPackage("..domain..")::test)
		.forEach { events.add(SimpleConditionEvent.violated(method, "${method.fullName} exposes ${it.name}")) }
}

@AnalyzeClasses(packages = ["bo.aynicode.base"], importOptions = [ImportOption.DoNotIncludeTests::class])
class ArchitectureTests {

	@ArchTest
	fun `dependencies point inward towards the domain`(classes: JavaClasses) = ADAPTERS.entries
		.fold(onionArchitecture().domainModels("..domain..").domainServices("..domain..").applicationServices("..application..")) { arch, (name, pkg) -> arch.adapter(name, pkg) }
		.withOptionalLayers(true)
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `every adapter package is registered`(classes: JavaClasses) = classes()
		.that().resideInAPackage("..adapter..")
		.should().resideInAnyPackage(*ADAPTERS.values.toTypedArray())
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `domain is pure Kotlin`(classes: JavaClasses) = noClasses()
		.that().resideInAPackage("..domain..").and().doNotHaveSimpleName("package-info")
		.should().dependOnClassesThat().resideInAnyPackage(
			"..adapter..", "..application..", "org.springframework..",
			"jakarta.persistence..", "jakarta.transaction..", "org.hibernate..",
		)
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `application is free of infrastructure`(classes: JavaClasses) = noClasses()
		.that().resideInAPackage("..application..").and().doNotHaveSimpleName("package-info")
		.should().dependOnClassesThat().resideInAnyPackage(
			"..adapter..", "jakarta.persistence..", "org.hibernate..",
			"org.springframework.data..", "org.springframework.web..",
		)
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `transactional classes live in application`(classes: JavaClasses) = noClasses()
		.that().resideOutsideOfPackage("..application..")
		.should().beAnnotatedWith(Transactional::class.java)
		.orShould().beAnnotatedWith(JakartaTransactional::class.java)
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `transactional methods live in application`(classes: JavaClasses) = noMethods()
		.that().areDeclaredInClassesThat().resideOutsideOfPackage("..application..")
		.should().beAnnotatedWith(Transactional::class.java)
		.orShould().beAnnotatedWith(JakartaTransactional::class.java)
		.allowEmptyShould(true)
		.check(classes)

	@ArchTest
	fun `controllers never expose domain objects`(classes: JavaClasses) = methods()
		.that().arePublic()
		.and().areDeclaredInClassesThat().resideInAPackage("..adapter.in.web..")
		.and().areDeclaredInClassesThat().areAnnotatedWith(RestController::class.java)
		.should(notExposeDomainTypes)
		.allowEmptyShould(true)
		.check(classes)

}
