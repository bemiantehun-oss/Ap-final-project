package dao;

import database.DBConnection;
import model.TransactionRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO (Data Access Object) for Transaction operations.
 *
 * Handles all database operations related to tool borrowing and returning:
 * - Record new borrow transactions
 * - Update transactions when tools are returned
 * - Retrieve all transactions and filter by status
 * - Calculate total borrowed quantity for dashboard metrics
 *
 * A transaction represents the lifecycle of a borrowed tool:
 * - Created with status "BORROWED" when a teacher borrows a tool
 * - Updated to status "RETURNED" when the tool is returned
 */
public class TransactionDAO {

    // SQL query constants for transaction management
    private static final String INSERT_TRANSACTION_SQL = "INSERT INTO transactions(transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, status) VALUES(?,?,?,?,?,?)";
    private static final String INSERT_RETURN_HISTORY_SQL = "INSERT INTO transactions(transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status) VALUES(?,?,?,?,?,?,?)";
    private static final String RETURN_TRANSACTION_SQL = "UPDATE transactions SET return_date = ?, status = ? WHERE transaction_id = ?";
    private static final String UPDATE_BORROWED_QUANTITY_SQL = "UPDATE transactions SET quantity_borrowed = ? WHERE transaction_id = ? AND status = 'BORROWED'";
    private static final String SELECT_BORROWED_SQL = "SELECT id, transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status FROM transactions WHERE status = 'BORROWED'";
    private static final String SELECT_ALL_TRANSACTIONS_SQL = "SELECT id, transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status FROM transactions";
    private static final String SEARCH_TRANSACTIONS_SQL = "SELECT id, transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status FROM transactions WHERE transaction_id LIKE ? OR teacher_id LIKE ? OR tool_id LIKE ?";
    private static final String SUM_BORROWED_QUANTITY_SQL = "SELECT SUM(quantity_borrowed) AS borrowed_quantity FROM transactions WHERE status = 'BORROWED'";
    private static final String SELECT_TRANSACTION_BY_ID_SQL = "SELECT id, transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status FROM transactions WHERE transaction_id = ?";
    private static final String CHECK_ACTIVE_BORROW_SQL = "SELECT 1 FROM transactions WHERE teacher_id = ? AND tool_id = ? AND status = 'BORROWED' LIMIT 1";
    private static final String CHECK_ACTIVE_BORROWS_FOR_TOOL_SQL = "SELECT 1 FROM transactions WHERE tool_id = ? AND status = 'BORROWED' LIMIT 1";
    private static final String COUNT_TRANSACTIONS_BY_PREFIX_SQL = "SELECT COUNT(*) AS transaction_count FROM transactions WHERE transaction_id LIKE ?";

    /**
     * Records a new tool borrowing transaction in the database.
     * Creates a transaction record when a teacher borrows a tool.
     *
     * @param record The TransactionRecord object containing borrow details
     * @return true if the transaction was successfully recorded, false otherwise
     */
    public boolean addTransaction(TransactionRecord record) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_TRANSACTION_SQL)) {
            statement.setString(1, record.getTransactionId());
            statement.setString(2, record.getTeacherId());
            statement.setString(3, record.getToolId());
            statement.setInt(4, record.getQuantityBorrowed());
            statement.setString(5, record.getBorrowDate());
            statement.setString(6, record.getStatus());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Marks a transaction as returned and records the return date.
     * Updates the transaction status to "RETURNED" when a teacher returns a tool.
     *
     * @param transactionId The unique transaction identifier
     * @param returnDate The date the tool was returned (typically today's date)
     * @return true if the update was successful, false otherwise
     */
    public boolean returnTransaction(String transactionId, String returnDate) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(RETURN_TRANSACTION_SQL)) {
            statement.setString(1, returnDate);
            statement.setString(2, "RETURNED");
            statement.setString(3, transactionId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    public boolean updateBorrowedQuantity(String transactionId, int quantityBorrowed) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_BORROWED_QUANTITY_SQL)) {
            statement.setInt(1, quantityBorrowed);
            statement.setString(2, transactionId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    public boolean addReturnHistory(TransactionRecord record) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_RETURN_HISTORY_SQL)) {
            statement.setString(1, record.getTransactionId());
            statement.setString(2, record.getTeacherId());
            statement.setString(3, record.getToolId());
            statement.setInt(4, record.getQuantityBorrowed());
            statement.setString(5, record.getBorrowDate());
            statement.setString(6, record.getReturnDate());
            statement.setString(7, record.getStatus());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all active (currently borrowed) transactions.
     * Used to show tools that are still in the hands of teachers.
     *
     * @return List of TransactionRecord objects with status "BORROWED"
     */
    public List<TransactionRecord> getBorrowedTransactions() {
        return getTransactionsBySql(SELECT_BORROWED_SQL);
    }

    /**
     * Retrieves all transactions (both borrowed and returned) from the database.
     * Used for complete history and dashboard metrics.
     *
     * @return List of all TransactionRecord objects
     */
    public List<TransactionRecord> getAllTransactions() {
        return getTransactionsBySql(SELECT_ALL_TRANSACTIONS_SQL);
    }

    /**
     * Searches for transactions matching a query string.
     * Searches across transaction ID, teacher ID, and tool ID.
     *
     * @param query The search query (e.g., "T-001" for a transaction or teacher)
     * @return List of matching TransactionRecord objects
     */
    public List<TransactionRecord> searchTransactions(String query) {
        return searchTransactions(query, "All", null, null);
    }

    /**
     * Searches for transactions using optional text, status, and borrow date filters.
     * Supports search across transaction ID, teacher ID, and tool ID.
     *
     * @param query the search query text
     * @param status transaction status filter: All, BORROWED, RETURNED
     * @param fromDate borrow date lower bound (inclusive) in YYYY-MM-DD format
     * @param toDate borrow date upper bound (inclusive) in YYYY-MM-DD format
     * @return list of matching TransactionRecord objects
     */
    public List<TransactionRecord> searchTransactions(String query, String status, String fromDate, String toDate) {
        List<TransactionRecord> transactions = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT id, transaction_id, teacher_id, tool_id, quantity_borrowed, borrow_date, return_date, status FROM transactions WHERE 1=1");
        List<Object> parameters = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (transaction_id LIKE ? OR teacher_id LIKE ? OR tool_id LIKE ?)");
            String parameter = "%" + query + "%";
            parameters.add(parameter);
            parameters.add(parameter);
            parameters.add(parameter);
        }

        if (status != null && !status.isBlank() && !status.equalsIgnoreCase("All")) {
            sql.append(" AND status = ?");
            parameters.add(status);
        }

        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND borrow_date >= ?");
            parameters.add(fromDate);
        }

        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND borrow_date <= ?");
            parameters.add(toDate);
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    transactions.add(mapRow(resultSet));
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return transactions;
    }

    /**
     * Gets the total quantity of tools currently borrowed (still outstanding).
     * Used for dashboard statistics to show "Borrowed Tools" count.
     *
     * @return Sum of all quantities in BORROWED transactions
     */
    public int getBorrowedQuantity() {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SUM_BORROWED_QUANTITY_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt("borrowed_quantity");
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Finds a specific transaction by its unique transaction ID.
     *
     * @param transactionId The unique transaction identifier
     * @return TransactionRecord object if found, null otherwise
     */
    public TransactionRecord findByTransactionId(String transactionId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_TRANSACTION_BY_ID_SQL)) {
            statement.setString(1, transactionId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return null;
    }

    /**
     * Checks whether a given teacher currently has an active borrow for a specific tool.
     * Prevents duplicate borrows of the same tool by the same teacher before return.
     *
     * @param teacherId The teacher identifier
     * @param toolId The tool identifier
     * @return true if an active BORROWED transaction exists, false otherwise
     */
    public boolean hasActiveBorrow(String teacherId, String toolId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(CHECK_ACTIVE_BORROW_SQL)) {
            statement.setString(1, teacherId);
            statement.setString(2, toolId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return false;
    }

    /**
     * Checks whether there are any active BORROWED transactions for the given tool.
     * Used to prevent deleting a tool that is currently borrowed by someone.
     *
     * @param toolId the tool identifier
     * @return true if any BORROWED transaction exists for the tool, false otherwise
     */
    public boolean hasActiveBorrowsForTool(String toolId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(CHECK_ACTIVE_BORROWS_FOR_TOOL_SQL)) {
            statement.setString(1, toolId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return false;
    }

    public int countTransactionsByPrefix(String prefix) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(COUNT_TRANSACTIONS_BY_PREFIX_SQL)) {
            statement.setString(1, prefix + "%");
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("transaction_count");
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Generic helper method to retrieve transactions using a SQL query.
     * Executes the provided SQL and maps all rows to TransactionRecord objects.
     *
     * @param sql The SQL query to execute
     * @return List of TransactionRecord objects from query results
     */
    private List<TransactionRecord> getTransactionsBySql(String sql) {
        List<TransactionRecord> transactions = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                transactions.add(mapRow(resultSet));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return transactions;
    }

    /**
     * Counts the number of active (BORROWED) items for a specific teacher.
     * Used for deletion validation to show how many items are still checked out.
     *
     * @param teacherId the teacher identifier
     * @return count of active BORROWED transactions for the teacher
     */
    public int countActiveBorrowsByTeacher(String teacherId) {
        String sql = "SELECT COUNT(*) AS borrow_count FROM transactions WHERE teacher_id = ? AND status = 'BORROWED'";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, teacherId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("borrow_count");
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Counts the number of active (BORROWED) instances of a specific tool.
     * Used for deletion validation to show how many units are still checked out.
     *
     * @param toolId the tool identifier
     * @return count of active BORROWED transactions for the tool
     */
    public int countActiveBorrowsByTool(String toolId) {
        String sql = "SELECT COUNT(*) AS borrow_count FROM transactions WHERE tool_id = ? AND status = 'BORROWED'";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, toolId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("borrow_count");
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Maps a database ResultSet row to a TransactionRecord object.
     * Helper method to extract column values and create a TransactionRecord instance.
     *
     * @param resultSet The SQL ResultSet to extract data from
     * @return A TransactionRecord object populated with data from the ResultSet
     * @throws SQLException if an error occurs reading the ResultSet
     */
    private TransactionRecord mapRow(ResultSet resultSet) throws SQLException {
        TransactionRecord record = new TransactionRecord();
        record.setId(resultSet.getInt("id"));
        record.setTransactionId(resultSet.getString("transaction_id"));
        record.setTeacherId(resultSet.getString("teacher_id"));
        record.setToolId(resultSet.getString("tool_id"));
        record.setQuantityBorrowed(resultSet.getInt("quantity_borrowed"));
        record.setBorrowDate(resultSet.getString("borrow_date"));
        record.setReturnDate(resultSet.getString("return_date"));
        record.setStatus(resultSet.getString("status"));
        return record;
    }
}
