package com.example.pictures.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zaxxer.hikari.HikariDataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseConfigTest {

    private final DatabaseConfig config = new DatabaseConfig();

    @Test
    void refusesToStartWithoutPasswords() {
        assertThatThrownBy(() -> config.dataSource("jdbc:h2:mem:unused", "app", "", "secret"))
                .isInstanceOf(StartupException.class)
                .hasMessageContaining("db_password");
        assertThatThrownBy(() -> config.dataSource("jdbc:h2:mem:unused", "app", "secret", ""))
                .isInstanceOf(StartupException.class)
                .hasMessageContaining("db_file_password");
    }

    @Test
    void cannotOpenTheDatabaseWithAWrongPassword(@TempDir Path directory) throws SQLException {
        String url = "jdbc:h2:file:" + directory.resolve("db");
        try (HikariDataSource dataSource = config.dataSource(url, "app", "right", "file-secret");
                Connection connection = dataSource.getConnection()) {
            connection.createStatement().execute("CREATE TABLE t (id INT)");
        }

        assertThatThrownBy(() -> config.dataSource(url, "app", "wrong", "file-secret"))
                .isInstanceOf(StartupException.class)
                .hasMessageContaining("Cannot open the database");
        assertThatThrownBy(() -> config.dataSource(url, "app", "right", "wrong"))
                .isInstanceOf(StartupException.class)
                .hasMessageContaining("Cannot open the database");
    }
}
