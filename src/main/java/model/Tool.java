package model;

/**
 * Model class representing a Tool in the Teaching Tools Management System.
 *
 * A Tool is a resource item in the inventory that:
 * - Has a unique tool ID for tracking
 * - Belongs to a category (e.g., "Electronics", "Stationery")
 * - Has a stock quantity that increases/decreases with borrowing
 * - Can be borrowed by teachers and returned
 *
 * The Tool model is used throughout the application for inventory management,
 * borrow/return transactions, and dashboard statistics.
 */
public class Tool {

    private int id;                 // Unique database identifier (auto-generated)
    private String toolId;          // Unique tool ID (e.g., "TOOL-001") - must be unique
    private String toolName;        // Name of the tool (e.g., "Projector", "Microscope")
    private String category;        // Category the tool belongs to (e.g., "Electronics")
    private int quantity;           // Current quantity available in stock
    private int isDeleted;          // Soft delete flag (0 = active, 1 = deleted)

    /**
     * No-argument constructor for creating an empty Tool object.
     */
    public Tool() {
    }

    /**
     * Constructor to create a Tool with all required fields.
     *
     * @param id the database identifier
     * @param toolId the unique tool ID
     * @param toolName the name of the tool
     * @param category the category of the tool
     * @param quantity the initial quantity in stock
     */
    public Tool(int id, String toolId, String toolName, String category, int quantity) {
        this(id, toolId, toolName, category, quantity, 0);
    }

    /**
     * Constructor to create a Tool with all fields including isDeleted flag.
     *
     * @param id the database identifier
     * @param toolId the unique tool ID
     * @param toolName the name of the tool
     * @param category the category of the tool
     * @param quantity the initial quantity in stock
     * @param isDeleted the soft delete flag (0 = active, 1 = deleted)
     */
    public Tool(int id, String toolId, String toolName, String category, int quantity, int isDeleted) {
        this.id = id;
        this.toolId = toolId;
        this.toolName = toolName;
        this.category = category;
        this.quantity = quantity;
        this.isDeleted = isDeleted;
    }

    /**
     * Gets the database identifier for this tool.
     *
     * @return the unique database ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the database identifier for this tool.
     *
     * @param id the unique database ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets the unique tool ID (e.g., "TOOL-001").
     *
     * @return the tool ID
     */
    public String getToolId() {
        return toolId;
    }

    /**
     * Sets the unique tool ID.
     * Must be unique across all tools in the inventory.
     *
     * @param toolId the tool ID to set
     */
    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    /**
     * Gets the name of the tool.
     *
     * @return the tool name
     */
    public String getToolName() {
        return toolName;
    }

    /**
     * Sets the name of the tool.
     *
     * @param toolName the tool name to set
     */
    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    /**
     * Gets the category this tool belongs to.
     *
     * @return the category
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the category this tool belongs to.
     *
     * @param category the category to set
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Gets the current quantity of this tool in stock.
     *
     * @return the quantity available
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Sets the quantity of this tool in stock.
     * This is typically updated when tools are borrowed or returned.
     *
     * @param quantity the quantity to set
     */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /**
     * Gets the soft delete flag for this tool.
     *
     * @return 0 if active, 1 if deleted
     */
    public int getIsDeleted() {
        return isDeleted;
    }

    /**
     * Sets the soft delete flag for this tool.
     *
     * @param isDeleted 0 for active, 1 for deleted
     */
    public void setIsDeleted(int isDeleted) {
        this.isDeleted = isDeleted;
    }
}
