package io.github.letitfly.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "security.jwt.secret=test-secret-key-for-context-tests-42-bytes")
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
