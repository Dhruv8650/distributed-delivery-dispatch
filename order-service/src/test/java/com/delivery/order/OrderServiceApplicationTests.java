package com.delivery.order;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@AutoConfigureMockMvc
class OrderServiceApplicationTests {

	@Container
	private static final PostgreSQLContainer<?> POSTGRES =
			new PostgreSQLContainer<>("postgres:16-alpine");

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void configurePostgres(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
		registry.add("spring.flyway.user", POSTGRES::getUsername);
		registry.add("spring.flyway.password", POSTGRES::getPassword);
	}

	@Test
	void contextLoads() {
	}

	@Test
	void postgresAndFlywayInfrastructureAreAvailable() {
		Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
		Integer appSchemaCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = 'app'",
				Integer.class
		);
		Integer successfulMigrationCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM app.flyway_schema_history "
						+ "WHERE version = '1' AND success = TRUE",
				Integer.class
		);

		Assertions.assertEquals(1, result);
		Assertions.assertEquals(1, appSchemaCount);
		Assertions.assertEquals(1, successfulMigrationCount);
	}

	@Test
	void healthEndpointsReportApplicationAndDatabaseReadiness() throws Exception {
		mockMvc.perform(get("/api/orders/health"))
				.andExpect(status().isOk())
				.andExpect(content().string("order service is running"));

		mockMvc.perform(get("/actuator/health/liveness"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		mockMvc.perform(get("/actuator/health/readiness"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

}
