package bo.aynicode.base

import org.junit.jupiter.api.Test
import org.springframework.modulith.core.ApplicationModules

class ModularityTests {

	@Test
	fun `modules only use each other's public API`() {
		ApplicationModules.of(BaseApplication::class.java).verify()
	}

}
