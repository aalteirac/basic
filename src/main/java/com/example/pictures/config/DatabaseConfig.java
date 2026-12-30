package com.example.pictures.config;

import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.NestedExceptionUtils;

/** Opens the encrypted H2 database. */
@Configuration
public class DatabaseConfig {

    @Bean
    HikariDataSource dataSource(
            @Value("${pictures.database.url}") String url,
            @Value("${pictures.database.username}") String username,
            @Value("${pictures.database.password}") String password,
            @Value("${pictures.database.file-password}") String filePassword) {
        requirePassword("db_password", password);
        requirePassword("db_file_password", filePassword);

        var dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url + ";CIPHER=AES;DB_CLOSE_ON_EXIT=FALSE");
        dataSource.setUsername(username);
        // H2 expects an encrypted database's password as "<file password> <user password>".
        dataSource.setPassword(filePassword + " " + password);
        checkConnection(dataSource, url);
        return dataSource;
    }

    static void requirePassword(String name, String value) {
        if (value.isBlank() || value.contains(" ")) {
            throw new StartupException(
                    "The database password '" + name + "' is missing or contains a space.",
                    "Run 'bash scripts/generate-secrets.sh', or set the " + name.toUpperCase() + " environment variable.");
        }
    }

    // Fail at startup with a readable message instead of on the first request.
    private void checkConnection(HikariDataSource dataSource, String url) {
        try (Connection connection = dataSource.getConnection()) {
            connection.isValid(1);
        } catch (SQLException | RuntimeException e) {
            dataSource.close();
            throw new StartupException(
                    "Cannot open the database " + url + ": " + NestedExceptionUtils.getMostSpecificCause(e).getMessage(),
                    "Check that no other copy of the app is using it. If the passwords changed, restore the old "
                            + "ones or delete the database files (this removes all stored pictures).");
        }
    }
}
