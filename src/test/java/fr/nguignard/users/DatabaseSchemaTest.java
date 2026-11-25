package fr.nguignard.users;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DatabaseSchemaTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Test
	void liquibaseRunsAtStartup() {
		var changelogTables = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'DATABASECHANGELOG'",
				Integer.class);

		assertThat(changelogTables).isEqualTo(1);
	}

	@Test
	void hibernateOnlyValidatesTheSchema() {
		var schemaAction = entityManagerFactory.getProperties().get("hibernate.hbm2ddl.auto");

		assertThat(schemaAction).isEqualTo("validate");
	}
}
