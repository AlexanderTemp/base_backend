package bo.aynicode.base.shared.config

import org.springframework.boot.autoconfigure.AbstractDependsOnBeanFactoryPostProcessor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import javax.sql.DataSource

@Configuration(proxyBeanMethods = false)
class DatabaseConfiguration {

	companion object {
		// Validate DatabaseProperties before Boot builds the DataSource, so a missing variable reports its own name
		@Bean
		@JvmStatic
		fun dataSourceDependsOnDatabaseProperties() = object : AbstractDependsOnBeanFactoryPostProcessor(DataSource::class.java, DatabaseProperties::class.java) {}
	}

}
