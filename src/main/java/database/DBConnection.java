package database;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;


/**
 * Database connection manager for the Teaching Tools Management System.
 *
 * Provides SQLite database connections for the application.
 *
 * Database File Location: ttms.db (stored in project root directory)
 * Database Type: SQLite 3
 *
 * Key Responsibilities:
 * - Create short-lived database connections
 * - Configure SQLite to wait briefly if another process is using the database
 * - Provide clean shutdown of the connection
 *
 * Usage:
 *   Connection conn = DBConnection.getConnection();
 *   // Use connection for queries
 */
public class DBConnection {

    // Path to the SQLite database file (stored in the project root directory)
    private static final Path DB_PATH = resolveProjectRoot().resolve("ttms.db");
    
    // JDBC connection string for SQLite
    private static final String URL = "jdbc:sqlite:" + DB_PATH.toAbsolutePath();

    /**
     * Private constructor to prevent instantiation.
     * This class uses static methods only (Singleton pattern).
     */
    private DBConnection() {
        // Private constructor to prevent instantiation
    }

    /**
     * Gets a configured database connection.
     *
     * A new connection is returned each time because DAO methods use try-with-resources
     * and close their connection after each operation.
     *
     * @return the active database connection
     * @throws SQLException if a database connection error occurs
     */
    public static Connection getConnection() throws SQLException {
        System.out.println("Using SQLite database: " + DB_PATH.toAbsolutePath());
        Connection connection = DriverManager.getConnection(URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 10000");
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    /**
     * Closes the database connection and releases resources.
     *
     * Called on application shutdown to properly clean up the database connection.
     * Safe to call even if connection is already closed or null.
     */
    public static void closeConnection() {
        // Connections are closed by each DAO method.
    }

    private static Path resolveProjectRoot() {
        Path currentPath = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        Path path = currentPath;
        while (path != null) {
            if (path.resolve("pom.xml").toFile().exists()) {
                return path;
            }
            path = path.getParent();
        }
        return currentPath;
    }
}

