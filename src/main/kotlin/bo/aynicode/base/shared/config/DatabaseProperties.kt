package bo.aynicode.base.shared.config

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

// Validates Boot's own spring.datasource keys so there is one source of truth; not a data class, so toString never leaks the password
@Validated
@ConfigurationProperties("spring.datasource")
class DatabaseProperties(
	@field:NotBlank @field:Pattern(regexp = "jdbc:postgresql://[^\$]+", message = "must be a jdbc:postgresql:// URL") val url: String = "",
	@field:NotBlank val username: String = "",
	@field:NotBlank val password: String = "",
)
