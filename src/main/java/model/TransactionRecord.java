package model;

/**
 * Model class representing a Transaction Record in the Teaching Tools Management System.
 *
 * A TransactionRecord represents the lifecycle of a tool borrowing event:
 * - When a teacher borrows a tool, a new transaction is created with status "BORROWED"
 * - When the tool is returned, the transaction is updated with return date and status "RETURNED"
 *
 * Transaction records provide a complete audit trail of:
 * - Which teacher borrowed which tool
 * - How many units were borrowed
 * - When it was borrowed and returned
 * - Current status (BORROWED or RETURNED)
 *
 * Used throughout the application for transaction tracking, returns, and dashboard metrics.
 */
public class TransactionRecord {

    private int id;                 // Unique database identifier (auto-generated)
    private String transactionId;   // Unique transaction ID (e.g., "TXN-001") - must be unique
    private String teacherId;       // Teacher ID who borrowed the tool
    private String toolId;          // Tool ID that was borrowed
    private int quantityBorrowed;   // Number of units borrowed (must be > 0)
    private String borrowDate;      // Date the tool was borrowed (e.g., "2024-01-15")
    private String returnDate;      // Date the tool was returned (null if still borrowed)
    private String status;          // Transaction status: "BORROWED" or "RETURNED"

    /**
     * No-argument constructor for creating an empty TransactionRecord object.
     */
    public TransactionRecord() {
    }

    /**
     * Constructor to create a TransactionRecord with all required fields.
     *
     * @param id the database identifier
     * @param transactionId the unique transaction ID
     * @param teacherId the ID of the teacher who borrowed
     * @param toolId the ID of the tool borrowed
     * @param quantityBorrowed the number of units borrowed
     * @param borrowDate the date borrowed
     * @param returnDate the date returned (null if still borrowed)
     * @param status the transaction status (BORROWED or RETURNED)
     */
    public TransactionRecord(int id, String transactionId, String teacherId, String toolId,
                             int quantityBorrowed, String borrowDate, String returnDate, String status) {
        this.id = id;
        this.transactionId = transactionId;
        this.teacherId = teacherId;
        this.toolId = toolId;
        this.quantityBorrowed = quantityBorrowed;
        this.borrowDate = borrowDate;
        this.returnDate = returnDate;
        this.status = status;
    }

    /**
     * Gets the database identifier for this transaction.
     *
     * @return the unique database ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the database identifier for this transaction.
     *
     * @param id the unique database ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets the unique transaction ID (e.g., "TXN-001").
     *
     * @return the transaction ID
     */
    public String getTransactionId() {
        return transactionId;
    }

    /**
     * Sets the unique transaction ID.
     * Must be unique across all transactions in the system.
     *
     * @param transactionId the transaction ID to set
     */
    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    /**
     * Gets the teacher ID of who borrowed the tool.
     *
     * @return the teacher ID
     */
    public String getTeacherId() {
        return teacherId;
    }

    /**
     * Sets the teacher ID of who borrowed the tool.
     *
     * @param teacherId the teacher ID to set
     */
    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    /**
     * Gets the tool ID of what was borrowed.
     *
     * @return the tool ID
     */
    public String getToolId() {
        return toolId;
    }

    /**
     * Sets the tool ID of what was borrowed.
     *
     * @param toolId the tool ID to set
     */
    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    /**
     * Gets the quantity of tools borrowed in this transaction.
     *
     * @return the number of units borrowed
     */
    public int getQuantityBorrowed() {
        return quantityBorrowed;
    }

    /**
     * Sets the quantity of tools borrowed in this transaction.
     * Should be a positive integer greater than 0.
     *
     * @param quantityBorrowed the number of units to set
     */
    public void setQuantityBorrowed(int quantityBorrowed) {
        this.quantityBorrowed = quantityBorrowed;
    }

    /**
     * Gets the date when the tool was borrowed.
     *
     * @return the borrow date (e.g., "2024-01-15")
     */
    public String getBorrowDate() {
        return borrowDate;
    }

    /**
     * Sets the date when the tool was borrowed.
     *
     * @param borrowDate the borrow date to set
     */
    public void setBorrowDate(String borrowDate) {
        this.borrowDate = borrowDate;
    }

    /**
     * Gets the date when the tool was returned.
     * This is null if the tool has not been returned yet.
     *
     * @return the return date (null if still borrowed)
     */
    public String getReturnDate() {
        return returnDate;
    }

    /**
     * Sets the date when the tool was returned.
     * Set this when processing a return, leaving it null for active borrows.
     *
     * @param returnDate the return date to set
     */
    public void setReturnDate(String returnDate) {
        this.returnDate = returnDate;
    }

    /**
     * Gets the current status of this transaction.
     *
     * @return the status: "BORROWED" or "RETURNED"
     */
    public String getStatus() {
        return status;
    }

    /**
     * Sets the status of this transaction.
     * Should be either "BORROWED" (active borrow) or "RETURNED" (completed borrow).
     *
     * @param status the status to set
     */
    public void setStatus(String status) {
        this.status = status;
    }
}
