# TTMS API Documentation

## Data Access Objects (DAOs) Reference

This document provides comprehensive documentation of all DAO methods available in the Teaching Tools Management System.

---

## UserDAO - Authentication

**Package**: `dao.UserDAO`  
**Purpose**: Handle user authentication and credential verification

### Methods

#### `authenticate(String username, String password) → User`

Authenticates a user by verifying their username and password.

**Parameters**:
- `username` (String): Login username
- `password` (String): Login password (plaintext)

**Returns**:
- `User`: User object if authentication succeeds
- `null`: If username not found or password incorrect

**Process**:
1. Query database by username only
2. If found, verify password hash using PasswordUtil.verifyPassword()
3. Return User object with ID, username, and password
4. Returns null if authentication fails

**Example**:
```java
UserDAO userDAO = new UserDAO();
User user = userDAO.authenticate("admin", "admin123");
if (user != null) {
    Session.setCurrentUser(user);  // Login successful
    // Navigate to Dashboard
} else {
    // Display error: Invalid credentials
}
```

**Security Notes**:
- Password is verified against SHA-256 hash stored in database
- Constant-time comparison prevents timing attacks
- Plain password is never stored or logged

---

## TeacherDAO - Teacher Management

**Package**: `dao.TeacherDAO`  
**Purpose**: CRUD operations and search for teacher records

### Methods

#### `addTeacher(Teacher teacher) → boolean`

Adds a new teacher to the database.

**Parameters**:
- `teacher` (Teacher): Teacher object with populated fields

**Returns**:
- `true`: If insertion successful
- `false`: If operation failed (including duplicate teacher_id)

**Required Fields in Teacher**:
- `teacherId`: Unique teacher identifier (enforced by unique constraint)
- `fullName`: Teacher's full name
- `department`: Department assignment
- `phoneNumber`: Contact phone number

**Example**:
```java
Teacher teacher = new Teacher();
teacher.setTeacherId("T001");
teacher.setFullName("John Smith");
teacher.setDepartment("Science");
teacher.setPhoneNumber("555-0123");

TeacherDAO dao = new TeacherDAO();
if (dao.addTeacher(teacher)) {
    // Success: Display confirmation
} else {
    // Error: Show duplicate teacher_id message
}
```

**Error Conditions**:
- Duplicate `teacher_id` (unique constraint violation)
- Null or empty required fields
- Database connection failure

---

#### `updateTeacher(Teacher teacher) → boolean`

Updates an existing teacher's information.

**Parameters**:
- `teacher` (Teacher): Teacher object with updated values

**Returns**:
- `true`: If update successful
- `false`: If operation failed or teacher not found

**Required Fields**:
- `teacherId`: Must match existing record (used for WHERE clause)
- `fullName`, `department`, `phoneNumber`: Updated values

**Example**:
```java
Teacher teacher = new Teacher();
teacher.setTeacherId("T001");  // Identifies which teacher to update
teacher.setFullName("John Smith");
teacher.setDepartment("Mathematics");
teacher.setPhoneNumber("555-0456");

TeacherDAO dao = new TeacherDAO();
if (dao.updateTeacher(teacher)) {
    // Success: Refresh table display
} else {
    // Error: Show error message
}
```

**SQL Executed**:
```sql
UPDATE teachers 
SET full_name = ?, department = ?, phone = ? 
WHERE teacher_id = ?
```

---

#### `deleteTeacher(String teacherId) → boolean`

Removes a teacher record from the database.

**Parameters**:
- `teacherId` (String): Unique teacher identifier to delete

**Returns**:
- `true`: If deletion successful
- `false`: If teacher not found or operation failed

**Example**:
```java
TeacherDAO dao = new TeacherDAO();
if (dao.deleteTeacher("T001")) {
    // Success: Remove from table display
} else {
    // Error: Show not found message
}
```

**Considerations**:
- Does not check for active borrowing transactions
- Consider preventing deletion if teacher has borrowed tools

---

#### `getAllTeachers() → List<Teacher>`

Retrieves all teacher records from the database.

**Returns**:
- `List<Teacher>`: List of all Teacher objects
- `Empty List`: If no teachers exist

**Example**:
```java
TeacherDAO dao = new TeacherDAO();
List<Teacher> teachers = dao.getAllTeachers();
for (Teacher t : teachers) {
    System.out.println(t.getFullName());
}
```

**Performance**:
- Returns all records (no pagination)
- Consider caching for large datasets

---

#### `searchTeachers(String query) → List<Teacher>`

Searches teachers by teacher ID or name using LIKE pattern.

**Parameters**:
- `query` (String): Search string (e.g., "T00", "Smith")

**Returns**:
- `List<Teacher>`: Matching teacher records
- `Empty List`: If no matches found

**Search Fields**:
- `teacher_id` (case-insensitive)
- `full_name` (case-insensitive)

**Example**:
```java
TeacherDAO dao = new TeacherDAO();
List<Teacher> results = dao.searchTeachers("Smith");
// Returns all teachers with "Smith" in name or ID
```

**SQL Pattern**:
```sql
SELECT * FROM teachers 
WHERE teacher_id LIKE '%query%' OR full_name LIKE '%query%'
```

---

#### `findByTeacherId(String teacherId) → Teacher`

Finds a specific teacher by unique teacher ID.

**Parameters**:
- `teacherId` (String): Unique teacher identifier

**Returns**:
- `Teacher`: Teacher object if found
- `null`: If teacher not found

**Example**:
```java
TeacherDAO dao = new TeacherDAO();
Teacher teacher = dao.findByTeacherId("T001");
if (teacher != null) {
    System.out.println(teacher.getFullName());
}
```

---

## ToolDAO - Tool Inventory Management

**Package**: `dao.ToolDAO`  
**Purpose**: CRUD operations, inventory management, and search for tools

### Methods

#### `addTool(Tool tool) → boolean`

Adds a new tool to the inventory.

**Parameters**:
- `tool` (Tool): Tool object with populated fields

**Returns**:
- `true`: If insertion successful
- `false`: If operation failed (including duplicate tool_id)

**Required Fields**:
- `toolId`: Unique tool identifier
- `toolName`: Name of the tool
- `category`: Tool category
- `quantity`: Initial stock quantity (should be >= 0)

**Example**:
```java
Tool tool = new Tool();
tool.setToolId("TOOL-001");
tool.setToolName("Projector");
tool.setCategory("Electronics");
tool.setQuantity(5);

ToolDAO dao = new ToolDAO();
if (dao.addTool(tool)) {
    // Success
} else {
    // Duplicate tool_id
}
```

---

#### `updateTool(Tool tool) → boolean`

Updates an existing tool's information.

**Parameters**:
- `tool` (Tool): Tool object with updated values

**Returns**:
- `true`: If update successful
- `false`: If operation failed

**Example**:
```java
Tool tool = new Tool();
tool.setToolId("TOOL-001");  // Identifies which tool
tool.setToolName("Projector");
tool.setCategory("Electronics");
tool.setQuantity(10);  // New quantity

ToolDAO dao = new ToolDAO();
dao.updateTool(tool);
```

---

#### `deleteTool(String toolId) → boolean`

Removes a tool from the inventory.

**Parameters**:
- `toolId` (String): Unique tool identifier

**Returns**:
- `true`: If deletion successful
- `false`: If tool not found

---

#### `getAllTools() → List<Tool>`

Retrieves all tools from inventory.

**Returns**:
- `List<Tool>`: All Tool objects
- `Empty List`: If inventory is empty

---

#### `searchTools(String query) → List<Tool>`

Searches tools by name or category.

**Parameters**:
- `query` (String): Search string

**Returns**:
- `List<Tool>`: Matching Tool objects

**Search Fields**:
- `tool_name`
- `category`

**Example**:
```java
ToolDAO dao = new ToolDAO();
List<Tool> electronics = dao.searchTools("Electronics");
```

---

#### `findByToolId(String toolId) → Tool`

Finds a specific tool by unique ID.

**Parameters**:
- `toolId` (String): Unique tool identifier

**Returns**:
- `Tool`: Tool object if found
- `null`: If not found

---

#### `getTotalQuantity() → int`

Gets total quantity of all tools combined.

**Returns**:
- `int`: Sum of all tool quantities
- `0`: If no tools exist

**Purpose**: Dashboard metric calculation

**Example**:
```java
ToolDAO dao = new ToolDAO();
int totalTools = dao.getTotalQuantity();
dashboardLabel.setText("Total Tools: " + totalTools);
```

---

#### `getToolCount() → int`

Gets count of different tool types in inventory.

**Returns**:
- `int`: Number of different tools
- `0`: If inventory is empty

**Example**:
```java
ToolDAO dao = new ToolDAO();
int types = dao.getToolCount();
```

**Difference from getTotalQuantity()**:
- `getToolCount()`: Number of different tools (e.g., 3 types)
- `getTotalQuantity()`: Total units of all tools (e.g., 25 units)

---

#### `updateQuantity(String toolId, int quantity) → boolean`

Updates only the quantity for a specific tool.

**Parameters**:
- `toolId` (String): Unique tool identifier
- `quantity` (int): New quantity value

**Returns**:
- `true`: If update successful
- `false`: If tool not found

**Purpose**: Stock adjustment during borrow/return

**Example**:
```java
ToolDAO dao = new ToolDAO();
// After borrowing 2 projectors with current stock of 5:
dao.updateQuantity("TOOL-001", 3);  // Update to 5 - 2 = 3
```

**Note**: No validation for negative quantities in DAO
(should be validated in controller)

---

## TransactionDAO - Borrow/Return Tracking

**Package**: `dao.TransactionDAO`  
**Purpose**: Record and manage tool borrowing transactions

### Methods

#### `addTransaction(TransactionRecord record) → boolean`

Records a new tool borrowing transaction.

**Parameters**:
- `record` (TransactionRecord): Transaction object with borrow details

**Returns**:
- `true`: If insertion successful
- `false`: If operation failed

**Required Fields**:
- `transactionId`: Unique transaction identifier
- `teacherId`: Teacher who borrowed
- `toolId`: Tool borrowed
- `quantityBorrowed`: Number of units borrowed (> 0)
- `borrowDate`: Date of borrowing
- `status`: Always "BORROWED" for new transactions

**Example**:
```java
TransactionRecord trans = new TransactionRecord();
trans.setTransactionId("TXN-001");
trans.setTeacherId("T001");
trans.setToolId("TOOL-001");
trans.setQuantityBorrowed(2);
trans.setBorrowDate("2024-01-15");
trans.setStatus("BORROWED");

TransactionDAO dao = new TransactionDAO();
if (dao.addTransaction(trans)) {
    // Success: Decrease stock
    toolDAO.updateQuantity("TOOL-001", 3);
}
```

---

#### `returnTransaction(String transactionId, String returnDate) → boolean`

Marks a transaction as returned.

**Parameters**:
- `transactionId` (String): Transaction identifier
- `returnDate` (String): Date of return

**Returns**:
- `true`: If update successful
- `false`: If transaction not found

**Changes**:
- Sets `return_date` to provided date
- Sets `status` to "RETURNED"

**Example**:
```java
TransactionDAO dao = new TransactionDAO();
if (dao.returnTransaction("TXN-001", "2024-01-20")) {
    // Success: Increase stock
    toolDAO.updateQuantity("TOOL-001", 5);
}
```

---

#### `getBorrowedTransactions() → List<TransactionRecord>`

Retrieves all active (not yet returned) borrowing transactions.

**Returns**:
- `List<TransactionRecord>`: Transactions with status "BORROWED"
- `Empty List`: If no active borrows

**Purpose**: Return module display

**Example**:
```java
TransactionDAO dao = new TransactionDAO();
List<TransactionRecord> active = dao.getBorrowedTransactions();
// Display in Return module for user to select
```

**SQL**:
```sql
SELECT * FROM transactions WHERE status = 'BORROWED'
```

---

#### `getAllTransactions() → List<TransactionRecord>`

Retrieves all transactions (borrowed and returned).

**Returns**:
- `List<TransactionRecord>`: All Transaction objects
- `Empty List`: If no transactions exist

**Purpose**: Complete history view, dashboard metrics

---

#### `searchTransactions(String query) → List<TransactionRecord>`

Searches transactions by ID, teacher, or tool.

**Parameters**:
- `query` (String): Search string

**Returns**:
- `List<TransactionRecord>`: Matching transactions

**Search Fields**:
- `transaction_id`
- `teacher_id`
- `tool_id`

**Example**:
```java
TransactionDAO dao = new TransactionDAO();
List<TransactionRecord> forTeacher = dao.searchTransactions("T001");
```

---

#### `getBorrowedQuantity() → int`

Gets total quantity of tools currently borrowed.

**Returns**:
- `int`: Sum of quantity_borrowed for all BORROWED status transactions
- `0`: If no active borrows

**Purpose**: Dashboard metric ("Borrowed Tools" count)

**Example**:
```java
TransactionDAO dao = new TransactionDAO();
int borrowed = dao.getBorrowedQuantity();
dashboardLabel.setText("Borrowed: " + borrowed + " units");
```

---

#### `findByTransactionId(String transactionId) → TransactionRecord`

Finds a specific transaction by unique ID.

**Parameters**:
- `transactionId` (String): Unique transaction identifier

**Returns**:
- `TransactionRecord`: Transaction if found
- `null`: If not found

---

## Usage Patterns

### Pattern 1: Adding Data
```java
// Controller receives user input
String teacherId = teacherIdField.getText();
String fullName = nameField.getText();
String department = deptField.getText();
String phone = phoneField.getText();

// Validate
if (teacherId.isEmpty() || fullName.isEmpty()) {
    errorLabel.setText("All fields required");
    return;
}

// Create model
Teacher teacher = new Teacher();
teacher.setTeacherId(teacherId);
teacher.setFullName(fullName);
teacher.setDepartment(department);
teacher.setPhoneNumber(phone);

// Call DAO
TeacherDAO dao = new TeacherDAO();
if (dao.addTeacher(teacher)) {
    successLabel.setText("Teacher added");
    refreshTable();
} else {
    errorLabel.setText("Failed to add (duplicate ID?)");
}
```

### Pattern 2: Searching
```java
String query = searchField.getText();
if (query.isEmpty()) {
    teacherTable.setItems(getAllTeachers());
} else {
    TeacherDAO dao = new TeacherDAO();
    List<Teacher> results = dao.searchTeachers(query);
    teacherTable.setItems(FXCollections.observableArrayList(results));
}
```

### Pattern 3: Dashboard Metrics
```java
ToolDAO toolDAO = new ToolDAO();
TransactionDAO transDAO = new TransactionDAO();

int total = toolDAO.getTotalQuantity();
int borrowed = transDAO.getBorrowedQuantity();
int available = total - borrowed;

totalToolsLabel.setText("Total: " + total);
borrowedLabel.setText("Borrowed: " + borrowed);
availableLabel.setText("Available: " + available);
```

---

## Error Handling

### Best Practices
```java
try {
    List<Teacher> teachers = dao.getAllTeachers();
    // Process results
} catch (Exception e) {
    e.printStackTrace();
    errorLabel.setText("Database error: " + e.getMessage());
}
```

### Return Values
- `true/false` methods: Check return value for success/failure
- `List` methods: Check isEmpty() to determine if results found
- `Object` methods: Check for null before using

---

## Performance Tips

1. **Caching**: Cache getAllTeachers() result if not modified frequently
2. **Pagination**: Implement for large result sets in search
3. **Lazy Loading**: Load data only when needed (tables show visible rows)
4. **Connection Reuse**: Use DBConnection.getConnection() (singleton)

---

## Security Notes

- All methods use PreparedStatements (SQL injection safe)
- Password verification uses constant-time comparison
- Transactions are verified with status checks
- Foreign key relationships enforced at database level

---

**Last Updated**: January 2025  
**Version**: 1.0.0
