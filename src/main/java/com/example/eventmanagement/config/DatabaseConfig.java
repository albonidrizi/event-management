package com.example.eventmanagement.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public final class DatabaseConfig {


    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/event_management?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USERNAME = "root";

    private DatabaseConfig() {
    }

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (ClassNotFoundException e) {

            throw new IllegalStateException("MySQL JDBC driver was not found", e);
        }
    }


    public static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                getSetting("DB_URL", "event.db.url", DEFAULT_URL),
                getSetting("DB_USERNAME", "event.db.username", DEFAULT_USERNAME),
                getRequiredSetting("DB_PASSWORD", "event.db.password")
        );
    }

    private static String getSetting(String environmentName, String systemPropertyName, String defaultValue) {


        String systemValue = System.getProperty(systemPropertyName);

        if (systemValue != null && !systemValue.isBlank()) {
            return systemValue;
        }

        String environmentValue = System.getenv(environmentName);

        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue;
        }

        return defaultValue;
    }

    private static String getRequiredSetting(String environmentName, String systemPropertyName) {
        String value = getSetting(environmentName, systemPropertyName, null);

        if (value == null) {
            throw new IllegalStateException(
                    environmentName + " environment variable or " + systemPropertyName + " JVM property is required"
            );
        }

        return value;
    }
}
