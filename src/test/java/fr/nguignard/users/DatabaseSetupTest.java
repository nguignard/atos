package fr.nguignard.users;

import java.sql.SQLException;

import javax.sql.DataSource;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DatabaseSetupTest {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private ApplicationContext context;

	@Test
	void dataSource_shouldBeTheH2InMemoryUsersDatabase_whenAppStarts() throws SQLException {
		try (var connection = dataSource.getConnection()) {
			var metaData = connection.getMetaData();

			assertThat(metaData.getDatabaseProductName()).isEqualTo("H2");
			assertThat(metaData.getURL()).isEqualTo("jdbc:h2:mem:users");
		}
	}

	@Test
	void hibernate_shouldOnlyValidateTheSchema_whenAppStarts() {
		var schemaAction = entityManagerFactory.getProperties().get("hibernate.hbm2ddl.auto");

		assertThat(schemaAction).isEqualTo("validate");
	}

	@Test
	void context_shouldHaveNoOpenInViewInterceptor_whenAppStarts() {
		assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
	}
}
