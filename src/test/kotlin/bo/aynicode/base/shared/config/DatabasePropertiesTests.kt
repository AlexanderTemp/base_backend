package bo.aynicode.base.shared.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.context.properties.bind.validation.BindValidationException
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.core.NestedExceptionUtils
import org.springframework.validation.FieldError

class DatabasePropertiesTests {

	@EnableConfigurationProperties(DatabaseProperties::class)
	class Config

	private val valid = mapOf("url" to "jdbc:postgresql://localhost:5432/base", "username" to "base", "password" to "secret")

	private fun runner(props: Map<String, String>) = ApplicationContextRunner()
		.withUserConfiguration(Config::class.java)
		.withPropertyValues(*props.map { (k, v) -> "spring.datasource.$k=$v" }.toTypedArray())

	private fun assertRejected(props: Map<String, String>, field: String) {
		runner(props).run {
			assertThat(it).hasFailed()
			val cause = NestedExceptionUtils.getMostSpecificCause(it.startupFailure!!)
			assertThat(cause).isInstanceOf(BindValidationException::class.java)
			assertThat((cause as BindValidationException).validationErrors.allErrors.map { e -> (e as FieldError).field })
				.containsExactly(field)
		}
	}

	@Test
	fun `valid properties bind`() {
		runner(valid).run {
			assertThat(it).hasNotFailed()
			val props = it.getBean(DatabaseProperties::class.java)
			assertThat(listOf(props.url, props.username, props.password))
				.containsExactly("jdbc:postgresql://localhost:5432/base", "base", "secret")
		}
	}

	@Test
	fun `blank password fails startup`() = assertRejected(valid + ("password" to " "), "password")

	@Test
	fun `missing username fails startup`() = assertRejected(valid - "username", "username")

	@Test
	fun `non-postgresql url fails startup`() = assertRejected(valid + ("url" to "jdbc:mysql://localhost/base"), "url")

	@Test
	fun `unresolved placeholder url fails startup`() = assertRejected(valid + ("url" to "jdbc:postgresql://\${DB_HOST}/base"), "url")

}
