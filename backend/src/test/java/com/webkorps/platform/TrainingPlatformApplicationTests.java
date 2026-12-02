package com.webkorps.platform;

import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("e2e")
@TestPropertySource(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
		"app.bootstrap.manager.name=Test Manager",
		"app.bootstrap.manager.email=test-manager@wtp.test",
		"app.bootstrap.manager.password=test-only-password"
})
class TrainingPlatformApplicationTests {

	@MockitoBean
	CommandLineRunner seedManager;

	@Test
	void contextLoads() {
	}

}
