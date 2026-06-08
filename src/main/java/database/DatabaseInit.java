package database;

import utility.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Database schema initialization for the Teaching Tools Management System.
 *
 * This class is responsible for:
 * - Creating all required database tables on application startup
 * - Seeding the database with default admin credentials
 * - Running one-time setup operations
 *
 * Tables Created:
 * 1. users - Administrator login credentials
 * 2. teachers - Teacher information
 * 3. tools - Teaching tools inventory
 * 4. transactions - Borrow/return transaction records
 *
 * Default Admin Credentials:
 * - Username: admin
 * - Password: admin123 (stored as SHA-256 hash with salt)
 *
 * Called once from MainApp.java at application startup via DatabaseInit.init()
 */
public class DatabaseInit {

    /**
     * SQL to create the users table.
     * Stores login credentials for system administrators.
     *
     * Fields:
     * - id: Auto-incrementing unique identifier
     * - username: Unique username (must be unique)
     * - password: SHA-256 hashed password with salt
     */
    private static final String CREATE_USERS_TABLE = "CREATE TABLE IF NOT EXISTS users ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "username TEXT UNIQUE NOT NULL, "
            + "password TEXT NOT NULL" + ");";

    /**
     * SQL to create the teachers table.
     * Stores information about teachers in the system.
     *
     * Fields:
     * - id: Auto-incrementing unique identifier
     * - teacher_id: Unique teacher identifier (e.g., "T001") - uniqueness enforced only for active teachers
     * - full_name: Teacher's full name
     * - department: Department the teacher belongs to
     * - phone: Contact phone number
     * - is_deleted: Soft delete flag (0 = active, 1 = deleted)
     */
    private static final String CREATE_TEACHERS_TABLE = "CREATE TABLE IF NOT EXISTS teachers ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "teacher_id TEXT NOT NULL, "
            + "full_name TEXT NOT NULL, "
            + "department TEXT NOT NULL, "
            + "phone TEXT NOT NULL, "
            + "is_deleted INTEGER DEFAULT 0" + ");";
    
    /**
     * SQL to create a unique index on teacher_id for active teachers only.
     * This allows deleted teacher IDs to be reused by new teachers.
     * The index ensures that each active teacher has a unique ID, but deleted IDs can be reused.
     */
    private static final String CREATE_ACTIVE_TEACHERS_UNIQUE_INDEX = "CREATE UNIQUE INDEX IF NOT EXISTS idx_active_teacher_id ON teachers(teacher_id) WHERE is_deleted = 0";

    /**
     * SQL to create the tools table.
     * Stores teaching tools in the inventory with stock quantities.
     *
     * Fields:
     * - id: Auto-incrementing unique identifier
     * - tool_id: Unique tool identifier (e.g., "TOOL-001") - uniqueness enforced only for active tools
     * - tool_name: Name of the tool
     * - category: Category the tool belongs to
     * - quantity: Current stock quantity available
     * - is_deleted: Soft delete flag (0 = active, 1 = deleted)
     */
    private static final String CREATE_TOOLS_TABLE = "CREATE TABLE IF NOT EXISTS tools ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "tool_id TEXT NOT NULL, "
            + "tool_name TEXT NOT NULL, "
            + "category TEXT NOT NULL, "
            + "quantity INTEGER NOT NULL, "
            + "is_deleted INTEGER DEFAULT 0" + ");";
    
    /**
     * SQL to create a unique index on tool_id for active tools only.
     * This allows deleted tool IDs to be reused by new tools.
     * The index ensures that each active tool has a unique ID, but deleted IDs can be reused.
     */
    private static final String CREATE_ACTIVE_TOOLS_UNIQUE_INDEX = "CREATE UNIQUE INDEX IF NOT EXISTS idx_active_tool_id ON tools(tool_id) WHERE is_deleted = 0";
    /**
     * SQL to create the transactions table.
     * Stores records of all tool borrowing and returning activities.
     *
     * Fields:
     * - id: Auto-incrementing unique identifier
     * - transaction_id: Unique transaction identifier (e.g., "TXN-001")
     * - teacher_id: Teacher who borrowed the tool (business logic ID, no FK constraint)
     * - tool_id: Tool that was borrowed (business logic ID, no FK constraint)
     * - quantity_borrowed: Number of units borrowed
     * - borrow_date: Date the tool was borrowed
     * - return_date: Date the tool was returned (null if still borrowed)
     * - status: Transaction status ("BORROWED" or "RETURNED")
     *
     * Note: Foreign key constraints are NOT used here because we support soft deletes
     * and ID reuse. Teachers and tools marked as deleted (is_deleted = 1) are filtered
     * in application queries, not database constraints.
     */
    private static final String CREATE_TRANSACTIONS_TABLE = "CREATE TABLE IF NOT EXISTS transactions ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "transaction_id TEXT UNIQUE NOT NULL, "
            + "teacher_id TEXT NOT NULL, "
            + "tool_id TEXT NOT NULL, "
            + "quantity_borrowed INTEGER NOT NULL, "
            + "borrow_date TEXT NOT NULL, "
            + "return_date TEXT, "
            + "status TEXT NOT NULL" + ");";

    /**
     * Initializes the database by creating all required tables and seeding default data.
     *
     * Called on application startup. Safe to call multiple times as it uses IF NOT EXISTS
     * to prevent errors if tables already exist.
     */
    public static void init() {
        try (Connection connection = DBConnection.getConnection()) {
            // Run migrations for existing databases (fixes schema issues)
            migrateToConditionalUniqueConstraints(connection);
            
            // Create all required tables
            createTable(connection, CREATE_USERS_TABLE);
            createTable(connection, CREATE_TEACHERS_TABLE);
            createTable(connection, CREATE_TOOLS_TABLE);
            
            // Create conditional unique indexes BEFORE transactions table
            // (foreign keys require the referenced columns to be unique)
            createTable(connection, CREATE_ACTIVE_TEACHERS_UNIQUE_INDEX);
            createTable(connection, CREATE_ACTIVE_TOOLS_UNIQUE_INDEX);
            
            // Now create transactions table (which references teachers and tools)
            createTable(connection, CREATE_TRANSACTIONS_TABLE);
            
            // Add migration for is_deleted columns (for existing databases)
            addColumnIfNotExists(connection, "teachers", "is_deleted", "INTEGER DEFAULT 0");
            addColumnIfNotExists(connection, "tools", "is_deleted", "INTEGER DEFAULT 0");
            
            // Insert default admin credentials
            insertDefaultAdmin(connection);
            insertDefaultTools(connection);
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    /**
     * Migrates existing databases with global UNIQUE constraints to conditional unique indexes.
     * For tables with data but old schema, this recreates the table without the global constraint.
     * This allows deleted teacher/tool IDs to be reused.
     *
     * @param connection the database connection to use
     */
    private static void migrateToConditionalUniqueConstraints(Connection connection) {
        try {
            // Check if teachers table exists and has data
            if (tableExists(connection, "teachers")) {
                migrateTableSchema(connection, "teachers", "teacher_id");
            }
            // Check if tools table exists and has data
            if (tableExists(connection, "tools")) {
                migrateTableSchema(connection, "tools", "tool_id");
            }
        } catch (SQLException e) {
            System.out.println("⚠ Migration check completed: " + e.getMessage());
        }
    }

    /**
     * Checks if a table exists in the database.
     *
     * @param connection the database connection
     * @param tableName the name of the table to check
     * @return true if the table exists, false otherwise
     * @throws SQLException if a database error occurs
     */
    private static boolean tableExists(Connection connection, String tableName) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type='table' AND name='" + tableName + "'")) {
            return resultSet.next();
        }
    }

    /**
     * Migrates a table by recreating it without the global UNIQUE constraint.
     * Uses a temporary table to preserve data during migration.
     *
     * @param connection the database connection
     * @param tableName the name of the table to migrate
     * @param idColumnName the name of the ID column (e.g., "teacher_id", "tool_id")
     * @throws SQLException if a database error occurs
     */
    private static void migrateTableSchema(Connection connection, String tableName, String idColumnName) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            // Check if the table has the old UNIQUE constraint by examining the schema
            String schemaQuery = "SELECT sql FROM sqlite_master WHERE type='table' AND name='" + tableName + "'";
            try (ResultSet resultSet = statement.executeQuery(schemaQuery)) {
                if (resultSet.next()) {
                    String originalSql = resultSet.getString("sql");
                    
                    // Only migrate if the table has the old UNIQUE constraint
                    if (originalSql != null && originalSql.contains(idColumnName + " TEXT UNIQUE")) {
                        System.out.println("⚠ Migrating " + tableName + " table to remove global UNIQUE constraint...");
                        
                        // Disable foreign keys for migration
                        statement.execute("PRAGMA foreign_keys = OFF");
                        
                        // Start transaction
                        statement.execute("BEGIN TRANSACTION");
                        
                        try {
                            // Step 1: Rename old table
                            statement.execute("ALTER TABLE " + tableName + " RENAME TO " + tableName + "_old");
                            
                            // Step 2: Recreate table without UNIQUE constraint (will be replaced by conditional index)
                            if (tableName.equals("teachers")) {
                                statement.execute(CREATE_TEACHERS_TABLE);
                            } else if (tableName.equals("tools")) {
                                statement.execute(CREATE_TOOLS_TABLE);
                            }
                            
                            // Step 3: Copy data back
                            String copyQuery;
                            if (tableName.equals("teachers")) {
                                copyQuery = "INSERT INTO teachers(id, teacher_id, full_name, department, phone, is_deleted) " +
                                           "SELECT id, teacher_id, full_name, department, phone, COALESCE(is_deleted, 0) FROM teachers_old";
                            } else {
                                copyQuery = "INSERT INTO tools(id, tool_id, tool_name, category, quantity, is_deleted) " +
                                           "SELECT id, tool_id, tool_name, category, quantity, COALESCE(is_deleted, 0) FROM tools_old";
                            }
                            statement.execute(copyQuery);
                            
                            // Step 4: Drop old table
                            statement.execute("DROP TABLE " + tableName + "_old");
                            
                            // Step 5: Create conditional unique index
                            if (tableName.equals("teachers")) {
                                statement.execute(CREATE_ACTIVE_TEACHERS_UNIQUE_INDEX);
                            } else if (tableName.equals("tools")) {
                                statement.execute(CREATE_ACTIVE_TOOLS_UNIQUE_INDEX);
                            }
                            
                            // Commit transaction
                            statement.execute("COMMIT");
                            System.out.println("✓ Successfully migrated " + tableName + " table");
                        } catch (SQLException e) {
                            // Rollback on error
                            try {
                                statement.execute("ROLLBACK");
                            } catch (SQLException ignored) {}
                            throw e;
                        } finally {
                            // Re-enable foreign keys after migration
                            try {
                                statement.execute("PRAGMA foreign_keys = ON");
                            } catch (SQLException ignored) {}
                        }
                    }
                }
            }
        }
    }

    /**
     * Adds a column to a table if it doesn't already exist.
     * Safe for existing databases that were created with older schema.
     *
     * @param connection the database connection to use
     * @param tableName the name of the table
     * @param columnName the name of the column to add
     * @param columnDefinition the column definition (type and constraints)
     */
    private static void addColumnIfNotExists(Connection connection, String tableName, String columnName, String columnDefinition) {
        String sql = "ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition;
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
            System.out.println("✓ Added column '" + columnName + "' to table '" + tableName + "'");
        } catch (SQLException e) {
            // Column already exists, which is fine
            if (e.getMessage().contains("duplicate column")) {
                System.out.println("✓ Column '" + columnName + "' already exists in table '" + tableName + "'");
            } else {
                System.out.println("⚠ Note: " + e.getMessage());
            }
        }
    }

    /**
     * Creates a database table by executing the provided SQL CREATE TABLE statement.
     *
     * The SQL should use "CREATE TABLE IF NOT EXISTS" to ensure idempotency.
     *
     * @param connection the database connection to use
     * @param sql the SQL CREATE TABLE statement
     * @throws SQLException if a database error occurs
     */
    private static void createTable(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * Inserts the default admin user if it doesn't already exist.
     *
     * Default Credentials:
     * - Username: admin
     * - Password: admin123 (stored as SHA-256 hash)
     *
     * Uses "INSERT OR IGNORE" to prevent errors if the admin user already exists.
     * The password is automatically hashed using PasswordUtil.hashPassword()
     *
     * @param connection the database connection to use
     * @throws SQLException if a database error occurs
     */
    private static void insertDefaultAdmin(Connection connection) throws SQLException {
        String insertAdmin = "INSERT INTO users(username,password) VALUES(?,?) "
                + "ON CONFLICT(username) DO UPDATE SET password = excluded.password";
        try (PreparedStatement preparedStatement = connection.prepareStatement(insertAdmin)) {
            preparedStatement.setString(1, "admin");
            // Password is hashed using SHA-256 with random salt for security
            preparedStatement.setString(2, PasswordUtil.hashPassword("admin123"));
            preparedStatement.executeUpdate();
        }
    }

    private static void insertDefaultTools(Connection connection) throws SQLException {
        String insertTool = "INSERT OR IGNORE INTO tools(tool_id, tool_name, category, quantity) VALUES(?,?,?,?)";
        String[][] tools = {
                {"TL-101", "Projector", "Electronics"},
                {"TL-102", "Laptop", "Electronics"},
                {"TL-103", "Whiteboard Marker", "Stationery"},
                {"TL-104", "Speaker", "Electronics"},
                {"TL-105", "Microphone", "Audio"},
                {"TL-106", "Extension Cable", "Electrical"},
                {"TL-107", "Tripod Stand", "Presentation"},
                {"TL-108", "Scientific Calculator", "Mathematics"}
        };

        try (PreparedStatement preparedStatement = connection.prepareStatement(insertTool)) {
            for (String[] tool : tools) {
                preparedStatement.setString(1, tool[0]);
                preparedStatement.setString(2, tool[1]);
                preparedStatement.setString(3, tool[2]);
                preparedStatement.setInt(4, 5);
                preparedStatement.addBatch();
            }
            preparedStatement.executeBatch();
        }
    }
}
