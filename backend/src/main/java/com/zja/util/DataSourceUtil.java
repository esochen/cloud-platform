package com.zja.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Provides the application's single HikariCP-backed {@link DataSource}.
 */
public final class DataSourceUtil {
    private static final String CONFIG_FILE = "db.properties";
    private static final int DEFAULT_MINIMUM_IDLE = 5;
    private static final int DEFAULT_MAXIMUM_POOL_SIZE = 20;
    private static final long DEFAULT_CONNECTION_TIMEOUT_MS = 30_000L;
    private static final long DEFAULT_VALIDATION_TIMEOUT_MS = 5_000L;
    private static final String DEFAULT_CONNECTION_TEST_QUERY = "SELECT 1";

    private static HikariDataSource dataSource;

    private DataSourceUtil() {
    }

    public static synchronized void initialize() {
        if (dataSource == null || dataSource.isClosed()) {
            dataSource = createDataSource();
        }
    }

    public static DataSource getDataSource() {
        initialize();
        return dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static synchronized void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static HikariDataSource createDataSource() {
        Properties properties = loadProperties();
        HikariConfig config = new HikariConfig();
        config.setPoolName("CloudPlatformHikariPool");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(requiredProperty(properties, "db.url"));
        config.setUsername(requiredProperty(properties, "db.username"));
        config.setPassword(requiredProperty(properties, "db.password"));
        config.setMinimumIdle(intProperty(properties, "db.minimumIdle", DEFAULT_MINIMUM_IDLE));
        config.setMaximumPoolSize(intProperty(properties, "db.maximumPoolSize", DEFAULT_MAXIMUM_POOL_SIZE));
        config.setConnectionTimeout(longProperty(properties, "db.connectionTimeout", DEFAULT_CONNECTION_TIMEOUT_MS));
        config.setValidationTimeout(longProperty(properties, "db.validationTimeout", DEFAULT_VALIDATION_TIMEOUT_MS));
        config.setConnectionTestQuery(properties.getProperty(
                "db.connectionTestQuery", DEFAULT_CONNECTION_TEST_QUERY).trim());
        return new HikariDataSource(config);
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = DataSourceUtil.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                throw new IllegalStateException(CONFIG_FILE + " was not found on the classpath");
            }
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load " + CONFIG_FILE, e);
        }
    }

    private static String requiredProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value.trim();
    }

    private static int intProperty(Properties properties, String key, int defaultValue) {
        return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)).trim());
    }

    private static long longProperty(Properties properties, String key, long defaultValue) {
        return Long.parseLong(properties.getProperty(key, String.valueOf(defaultValue)).trim());
    }
}
