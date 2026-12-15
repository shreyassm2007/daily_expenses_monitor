package database;

import exception.DatabaseException;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections strictly to the MySQL 'expense_monitor' database.
 * Never hardcodes database passwords: reads credentials from JVM system properties
 * (-Ddb.user, -Ddb.password), environment variables (DB_USER, DB_PASSWORD),
 * or a local gitignored config/db.properties file.
 */
public class DatabaseConnection {

    private static final String MYSQL_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/expense_monitor?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=3000";
    private static final String DEFAULT_USER = "root";
    private static final String PROPERTIES_PATH = "config/db.properties";

    private DatabaseConnection() {
        // Utility class: prevent direct instantiation
    }

    /**
     * Opens and returns a JDBC Connection to MySQL using DriverManager.
     */
    public static Connection getConnection() throws DatabaseException {
        Properties fileProps = loadPropertiesFile();

        String driver = getConfig("db.driver", "DB_DRIVER", fileProps, MYSQL_DRIVER);
        String url = getConfig("db.url", "DB_URL", fileProps, DEFAULT_URL);
        String user = getConfig("db.user", "DB_USER", fileProps, DEFAULT_USER);
        String password = getConfig("db.password", "DB_PASSWORD", fileProps, null);

        if (password == null) {
            throw new DatabaseException(
                    "MySQL password is not configured. Please set DB_PASSWORD environment variable, "
                            + "pass -Ddb.password=..., or configure config/db.properties (see config/db.properties.example).",
                    null
            );
        }

        try {
            Class.forName(driver);
            return DriverManager.getConnection(url, user, password);
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("MySQL JDBC Driver not found. Ensure mysql-connector-j JAR is in lib/.", e);
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Cannot connect to MySQL database 'expense_monitor'. Make sure MySQL Server is running and credentials are valid. ("
                            + e.getMessage() + ")",
                    e
            );
        }
    }

    private static Properties loadPropertiesFile() {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(PROPERTIES_PATH)) {
            props.load(fis);
        } catch (IOException ignored) {
            // Optional file; credentials may come from environment variables or -D properties
        }
        return props;
    }

    private static String getConfig(String sysProp, String envVar, Properties fileProps, String defaultValue) {
        String prop = System.getProperty(sysProp);
        if (prop != null) {
            return prop;
        }
        String env = System.getenv(envVar);
        if (env != null) {
            return env;
        }
        String fromFile = fileProps.getProperty(sysProp);
        if (fromFile != null) {
            return fromFile.trim();
        }
        return defaultValue;
    }
}
