package fr.nguignard.users;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the setup of the embedded H2 database.
 */
@SpringBootTest
class EmbeddedDatabaseTest {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private ApplicationContext context;

	@Test
	void usesH2InMemory() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			DatabaseMetaData metaData = connection.getMetaData();

			assertThat(metaData.getDatabaseProductName()).isEqualTo("H2");
			assertThat(metaData.getURL()).startsWith("jdbc:h2:mem:");
		}
	}

	@Test
	void usesFixedDatabaseName() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			assertThat(connection.getMetaData().getURL()).isEqualTo("jdbc:h2:mem:users");
		}
	}

	@Test
	void openInViewIsOff() {
		assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
	}
}
