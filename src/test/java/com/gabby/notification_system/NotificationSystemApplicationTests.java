package com.gabby.notification_system;

import com.gabby.notification_system.config.PostgresTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfig.class)
class NotificationSystemApplicationTests {

	@Test
	void contextLoads() {
	}

}
