package dao;

import database.DBConnection;
import model.Tool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO (Data Access Object) for Tool entity operations.
 *
 * This class manages all database operations for teaching tools:
 * - Add/update/delete tools from the inventory
 * - Search and filter tools by name or category
 * - Track and update tool quantities
 * - Calculate total available tools
 *
 * Uses PreparedStatements throughout to prevent SQL injection vulnerabilities.
 */
public class ToolDAO {

    // SQL query constants for database operations
    private static final String INSERT_TOOL_SQL = "INSERT INTO tools(tool_id, tool_name, category, quantity, is_deleted) VALUES(?,?,?,?,?)";
    private static final String UPDATE_TOOL_SQL = "UPDATE tools SET tool_name = ?, category = ?, quantity = ? WHERE tool_id = ? AND is_deleted = 0";
    private static final String DELETE_TOOL_SQL = "UPDATE tools SET is_deleted = 1 WHERE tool_id = ?";
    private static final String SELECT_ALL_TOOLS_SQL = "SELECT id, tool_id, tool_name, category, quantity, is_deleted FROM tools WHERE is_deleted = 0";
    private static final String SEARCH_TOOL_SQL = "SELECT id, tool_id, tool_name, category, quantity, is_deleted FROM tools WHERE is_deleted = 0 AND (tool_name LIKE ? OR category LIKE ?)";
    private static final String SELECT_BY_TOOL_ID_SQL = "SELECT id, tool_id, tool_name, category, quantity, is_deleted FROM tools WHERE tool_id = ? AND is_deleted = 0";
    private static final String SELECT_ALL_TOOL_IDS_SQL = "SELECT tool_id FROM tools";
    private static final String SELECT_BY_NAME_AND_CATEGORY_SQL = "SELECT id, tool_id, tool_name, category, quantity, is_deleted FROM tools WHERE is_deleted = 0 AND LOWER(tool_name) = LOWER(?) AND LOWER(category) = LOWER(?)";
    private static final String SUM_QUANTITY_SQL = "SELECT SUM(quantity) AS total_quantity FROM tools WHERE is_deleted = 0";
    private static final String COUNT_TOOLS_SQL = "SELECT COUNT(*) AS tool_count FROM tools WHERE is_deleted = 0";
    private static final String UPDATE_QUANTITY_SQL = "UPDATE tools SET quantity = ? WHERE tool_id = ? AND is_deleted = 0";

    /**
     * Adds a new tool to the inventory database.
     *
     * @param tool The Tool object containing tool details
     * @return true if the insertion was successful, false otherwise
     */
    public boolean addTool(Tool tool) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_TOOL_SQL)) {
            statement.setString(1, tool.getToolId());
            statement.setString(2, tool.getToolName());
            statement.setString(3, tool.getCategory());
            statement.setInt(4, tool.getQuantity());
            statement.setInt(5, 0); // is_deleted = 0 (active)
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Updates an existing tool's information in the inventory.
     *
     * @param tool The Tool object with updated details
     * @return true if the update was successful, false otherwise
     */
    public boolean updateTool(Tool tool) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_TOOL_SQL)) {
            statement.setString(1, tool.getToolName());
            statement.setString(2, tool.getCategory());
            statement.setInt(3, tool.getQuantity());
            statement.setString(4, tool.getToolId());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Deletes a tool from the inventory by tool ID.
     *
     * @param toolId The unique identifier of the tool to delete
     * @return true if deletion was successful, false otherwise
     */
    public boolean deleteTool(String toolId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_TOOL_SQL)) {
            statement.setString(1, toolId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all tools from the inventory.
     *
     * @return List of all Tool objects, empty list if no tools exist
     */
    public List<Tool> getAllTools() {
        List<Tool> tools = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_TOOLS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tools.add(mapRow(resultSet));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return tools;
    }

    /**
     * Searches for tools matching a query string.
     * Searches in both tool name and category fields.
     *
     * @param query The search query string (e.g., "projector" or "electronics")
     * @return List of matching Tool objects
     */
    public List<Tool> searchTools(String query) {
        List<Tool> tools = new ArrayList<>();
        String parameter = "%" + query + "%";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SEARCH_TOOL_SQL)) {
            statement.setString(1, parameter);
            statement.setString(2, parameter);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tools.add(mapRow(resultSet));
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return tools;
    }

    /**
     * Finds a specific tool by its unique tool ID.
     *
     * @param toolId The unique tool identifier
     * @return Tool object if found, null otherwise
     */
    public Tool findByToolId(String toolId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_TOOL_ID_SQL)) {
            statement.setString(1, toolId);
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
     * Gets all tool IDs from the database (including soft-deleted ones).
     * This is used for generating new tool IDs to ensure no duplicates are created.
     *
     * @return List of all tool IDs in the database
     */
    public List<String> getAllToolIds() {
        List<String> toolIds = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_TOOL_IDS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                toolIds.add(resultSet.getString("tool_id"));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return toolIds;
    }

    /**
     * Gets only active tool IDs from the database (excluding soft-deleted ones).
     * This is used for tracking which IDs are currently in use.
     *
     * @return List of active tool IDs
     */
    public List<String> getActiveToolIds() {
        List<String> toolIds = new ArrayList<>();
        String activeToolIdsSql = "SELECT tool_id FROM tools WHERE is_deleted = 0";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(activeToolIdsSql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                toolIds.add(resultSet.getString("tool_id"));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return toolIds;
    }

    public Tool findByNameAndCategory(String toolName, String category) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_NAME_AND_CATEGORY_SQL)) {
            statement.setString(1, toolName);
            statement.setString(2, category);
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
     * Gets the total quantity of all tools in the inventory.
     * Used for dashboard statistics.
     *
     * @return Sum of all tool quantities
     */
    public int getTotalQuantity() {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SUM_QUANTITY_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt("total_quantity");
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Gets the total count of different tool types in inventory.
     * Used for dashboard metrics.
     *
     * @return Number of different tools
     */
    public int getToolCount() {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(COUNT_TOOLS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt("tool_count");
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return 0;
    }

    /**
     * Updates the quantity of a specific tool.
     * Called when tools are borrowed or returned.
     *
     * @param toolId The tool identifier
     * @param quantity The new quantity value
     * @return true if update was successful, false otherwise
     */
    public boolean updateQuantity(String toolId, int quantity) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_QUANTITY_SQL)) {
            statement.setInt(1, quantity);
            statement.setString(2, toolId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Maps a database ResultSet row to a Tool object.
     * Helper method to extract column values and create a Tool instance.
     *
     * @param resultSet The SQL ResultSet to extract data from
     * @return A Tool object populated with data from the ResultSet
     * @throws SQLException if an error occurs reading the ResultSet
     */
    private Tool mapRow(ResultSet resultSet) throws SQLException {
        Tool tool = new Tool();
        tool.setId(resultSet.getInt("id"));
        tool.setToolId(resultSet.getString("tool_id"));
        tool.setToolName(resultSet.getString("tool_name"));
        tool.setCategory(resultSet.getString("category"));
        tool.setQuantity(resultSet.getInt("quantity"));
        tool.setIsDeleted(resultSet.getInt("is_deleted"));
        return tool;
    }
}
