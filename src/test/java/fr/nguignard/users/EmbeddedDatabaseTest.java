package fr.nguignard.users;

import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class EmbeddedDatabaseTest {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private ApplicationContext context;

	@Test
	void dataSource_shouldBeH2InMemory_whenAppStarts() throws SQLException {
		try (var connection = dataSource.getConnection()) {
			var metaData = connection.getMetaData();

			assertThat(metaData.getDatabaseProductName()).isEqualTo("H2");
			assertThat(metaData.getURL()).startsWith("jdbc:h2:mem:");
		}
	}

	@Test
	void dataSource_shouldUseTheUsersDatabase_whenAppStarts() throws SQLException {
		try (var connection = dataSource.getConnection()) {
			assertThat(connection.getMetaData().getURL()).isEqualTo("jdbc:h2:mem:users");
		}
	}

	@Test
	void context_shouldHaveNoOpenInViewInterceptor_whenAppStarts() {
		assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
	}
}
