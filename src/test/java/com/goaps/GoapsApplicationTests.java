package com.goaps;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:testdb",
		"spring.datasource.driverClassName=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=password",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"jwt.secret-key=VGhpcy1pcy1hLXRlc3Qtc2VjcmV0LWtleS1qb24xMjM0"
})
class GoapsApplicationTests {

	@Test
	void contextLoads() {
	}

}
