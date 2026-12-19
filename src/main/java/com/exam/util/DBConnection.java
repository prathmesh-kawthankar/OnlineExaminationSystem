package com.exam.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Reusable JDBC connection utility for the Online Examination System.
 *
 * <p>Resolves database credentials from environment variables first, then from an
 * external {@code db.properties} configuration file outside the Git repository:
 * <ol>
 *   <li>Environment variables: {@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD}</li>
 *   <li>External file path from {@code OES_DB_CONFIG} env var or {@code -Does.db.config} JVM property</li>
 *   <li>External file at {@code ${user.home}/.oes/db.properties}</li>
 *   <li>External file at {@code ${catalina.base}/conf/oes-db.properties} (Tomcat deployments)</li>
 * </ol>
 */
public final class DBConnection {

    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";

    private static final String ENV_DB_URL = "DB_URL";
    private static final String ENV_DB_USER = "DB_USER";
    private static final String ENV_DB_PASSWORD = "DB_PASSWORD";
    private static final String ENV_DB_CONFIG = "OES_DB_CONFIG";
    private static final String SYS_DB_CONFIG = "oes.db.config";

    private static final String PROP_URL = "db.url";
    private static final String PROP_USER = "db.user";
    private static final String PROP_PASSWORD = "db.password";

    static {
        try {
            Class.forName(MYSQL_DRIVER);
        } catch (ClassNotFoundException ex) {
            throw new ExceptionInInitializerError(
                    "MySQL Connector/J driver not found on classpath: " + MYSQL_DRIVER);
        }
    }

    private DBConnection() {
        // Utility class; prevent instantiation.
    }

    /**
     * Opens and returns a new JDBC {@link Connection} using externally configured credentials.
     * Callers are responsible for closing the returned connection (e.g., via try-with-resources).
     *
     * @return an active MySQL JDBC connection
     * @throws SQLException if configuration is missing/invalid or the database connection fails
     */
    public static Connection getConnection() throws SQLException {
        DbConfig config = loadConfig();
        try {
            return DriverManager.getConnection(config.url(), config.user(), config.password());
        } catch (SQLException ex) {
            throw new SQLException(
                    "Unable to connect to MySQL database at configured URL. "
                            + "Verify MySQL server status, database existence, and credentials. Details: "
                            + ex.getMessage(),
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex);
        }
    }

    /**
     * Verifies whether a JDBC connection can be established and validated.
     *
     * @return {@code true} if MySQL is reachable and responds within 5 seconds; {@code false} otherwise
     */
    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection != null && connection.isValid(5);
        } catch (SQLException ex) {
            return false;
        }
    }

    private static DbConfig loadConfig() throws SQLException {
        Properties fileProps = loadExternalProperties();

        String url = firstNonBlank(System.getenv(ENV_DB_URL), fileProps.getProperty(PROP_URL));
        String user = firstNonBlank(System.getenv(ENV_DB_USER), fileProps.getProperty(PROP_USER));
        String password = firstNonNull(System.getenv(ENV_DB_PASSWORD), fileProps.getProperty(PROP_PASSWORD));

        if (isBlank(url) || isBlank(user) || password == null || isPlaceholder(user) || isPlaceholder(password)) {
            throw new SQLException(
                    "Database configuration is incomplete. Set DB_URL, DB_USER, and DB_PASSWORD "
                            + "environment variables, or create an external properties file at "
                            + getDefaultUserConfigPath() + " (or specify OES_DB_CONFIG).");
        }

        return new DbConfig(url.trim(), user.trim(), password);
    }

    private static Properties loadExternalProperties() throws SQLException {
        Properties properties = new Properties();
        for (Path candidate : getCandidateConfigPaths()) {
            if (Files.isRegularFile(candidate)) {
                try (InputStream input = Files.newInputStream(candidate)) {
                    properties.load(input);
                    return properties;
                } catch (IOException ex) {
                    throw new SQLException(
                            "Failed to read external database configuration file: " + candidate, ex);
                }
            }
        }
        return properties;
    }

    private static List<Path> getCandidateConfigPaths() {
        List<Path> paths = new ArrayList<>();

        String configuredPath = firstNonBlank(System.getProperty(SYS_DB_CONFIG), System.getenv(ENV_DB_CONFIG));
        if (!isBlank(configuredPath)) {
            paths.add(Paths.get(configuredPath.trim()));
        }

        paths.add(getDefaultUserConfigPath());

        String catalinaBase = System.getProperty("catalina.base");
        if (!isBlank(catalinaBase)) {
            paths.add(Paths.get(catalinaBase.trim(), "conf", "oes-db.properties"));
        }

        return paths;
    }

    private static Path getDefaultUserConfigPath() {
        return Paths.get(System.getProperty("user.home"), ".oes", "db.properties");
    }

    private static String firstNonBlank(String primary, String fallback) {
        return !isBlank(primary) ? primary : fallback;
    }

    private static String firstNonNull(String primary, String fallback) {
        return primary != null ? primary : fallback;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isPlaceholder(String value) {
        String trimmed = value.trim();
        return trimmed.startsWith("YOUR_") || trimmed.equalsIgnoreCase("changeme");
    }

    private record DbConfig(String url, String user, String password) {
    }
}
