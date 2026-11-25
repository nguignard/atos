package fr.nguignard.users;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the app uses an H2 database in memory.
 */
@SpringBootTest
class EmbeddedDatabaseTest {

	@Autowired
	private DataSource dataSource;

	@Test
	void usesH2InMemory() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			DatabaseMetaData metaData = connection.getMetaData();

			assertThat(metaData.getDatabaseProductName()).isEqualTo("H2");
			assertThat(metaData.getURL()).startsWith("jdbc:h2:mem:");
		}
	}
}
