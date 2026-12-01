package bo.aynicode.base

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class BaseApplication

fun main(args: Array<String>) {
	runApplication<BaseApplication>(*args)
}
