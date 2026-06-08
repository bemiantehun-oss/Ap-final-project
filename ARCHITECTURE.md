# TTMS Architecture & Design Documentation

## System Architecture Overview

The Teaching Tools Management System uses a **layered MVC (Model-View-Controller)** architecture with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────┐
│                    VIEW LAYER (FXML/JavaFX)                 │
│  ┌──────────┬──────────┬───────────┬────────┬────────────┐  │
│  │Splash.fxml│Login.fxml│Dashboard  │Teacher │ Borrow   │...│
│  └──────────┴──────────┴───────────┴────────┴────────────┘  │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│               CONTROLLER LAYER (Event Handlers)             │
│  ┌──────────────┬──────────────┬──────────────────────────┐ │
│  │SplashController│LoginController│TeacherManagement...  │ │
│  └──────────────┴──────────────┴──────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│                    MODEL LAYER (Data Objects)               │
│  ┌─────────┬─────────┬──────┬──────────────┐               │
│  │User.java│Teacher  │Tool  │Transaction   │               │
│  └─────────┴─────────┴──────┴──────────────┘               │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│              DAO LAYER (Data Access Objects)                │
│  ┌───────────┬──────────┬───────────┬──────────────┐        │
│  │UserDAO    │TeacherDAO│ToolDAO    │TransactionDAO│        │
│  └───────────┴──────────┴───────────┴──────────────┘        │
└─────────────────────────────────────────────────────────────┘
                           ↓
┌─────────────────────────────────────────────────────────────┐
│               DATABASE LAYER (SQLite)                       │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ DBConnection (Singleton) | DatabaseInit (Setup)     │  │
│  │ SQLite Database: ttms.db (4 tables)                   │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
        ↓
┌──────────────────────────────┐
│    UTILITY LAYER             │
│  ┌──────────┬─────────────┐  │
│  │PasswordUtil│ Session  │  │
│  └──────────┴─────────────┘  │
└──────────────────────────────┘
```

## Detailed Component Description

### 1. View Layer (FXML)

**Location**: `src/main/resources/fxml/`

#### Responsibility
- Define user interface layouts
- Specify UI elements and their properties
- Connect to controller event handlers via `@FXML` annotations

#### Components
| File | Screen | Purpose |
|------|--------|---------|
| App.fxml | Root Container | Main application window |
| Splash.fxml | Loading Screen | Initial display (2 second delay) |
| Login.fxml | Authentication | Username/password entry |
| Dashboard.fxml | Home Screen | Navigation hub with metrics |
| TeacherManagement.fxml | Teacher CRUD | Add/update/delete teachers |
| ToolManagement.fxml | Tool CRUD | Add/update/delete tools |
| Borrow.fxml | Borrow Module | Record tool borrowing |
| Return.fxml | Return Module | Record tool returning |
| Search.fxml | Search Interface | 3-tab search (Teachers/Tools/Transactions) |

#### Styling
- **File**: `styles.css`
- **Features**: Gradients, shadows, hover effects, form styling
- **Application**: Applied globally via Scene stylesheet

### 2. Controller Layer (JavaFX Controllers)

**Location**: `src/main/java/controller/`

#### Responsibility
- Handle user interactions (button clicks, text input)
- Validate user input
- Call DAO methods for data operations
- Update View with results
- Manage navigation between screens

#### Controller Responsibilities

##### SplashController
```java
initialize() → PauseTransition(2s) → Load Login Screen
```
- Displays splash screen for 2 seconds
- Transitions to login screen automatically

##### LoginController
```java
handleLoginAction()
├─ Validate username/password not empty
├─ Call UserDAO.authenticate()
├─ If valid: setCurrentUser() → Load Dashboard
└─ If invalid: Display error message
```
- Authenticates user credentials
- Uses PasswordUtil for secure verification
- Stores authenticated user in Session

##### DashboardController
```java
initialize()
├─ Display total tools count (ToolDAO.getToolCount())
├─ Display borrowed quantity (TransactionDAO.getBorrowedQuantity())
├─ Display available quantity (ToolDAO.getTotalQuantity() - borrowed)
└─ Setup navigation buttons
```
- Shows system overview metrics
- Provides navigation to all modules
- Updates metrics in real-time

##### TeacherManagementController
```
Add Teacher → Call TeacherDAO.addTeacher() → Refresh table
Update Teacher → Call TeacherDAO.updateTeacher() → Refresh table
Delete Teacher → Call TeacherDAO.deleteTeacher() → Refresh table
Search → Call TeacherDAO.searchTeachers(query) → Display results
```
- Full CRUD operations for teachers
- Validates unique teacher_id
- Displays results in TableView

##### ToolManagementController
```
Add Tool → Call ToolDAO.addTool() → Refresh table
Update Tool → Call ToolDAO.updateTool() → Refresh table (quantity ≥ 0)
Delete Tool → Call ToolDAO.deleteTool() → Refresh table
Search → Call ToolDAO.searchTools(query) → Display results
```
- Full CRUD operations for tools
- Validates quantity >= 0
- Prevents negative stock

##### BorrowController
```
Select Teacher + Tool + Quantity
  ↓
Validate: Quantity ≤ Available Stock
  ↓
TransactionDAO.addTransaction()
  ↓
ToolDAO.updateQuantity(tool, newQuantity)
  ↓
Display success message
```
- Records borrowing transactions
- Decreases tool stock automatically
- Validates sufficient availability

##### ReturnController
```
Display: SELECT * FROM transactions WHERE status='BORROWED'
  ↓
Select transaction to return
  ↓
TransactionDAO.returnTransaction()
  ↓
ToolDAO.updateQuantity(tool, newQuantity)
  ↓
Display success message
```
- Shows currently borrowed items
- Marks transaction as RETURNED
- Increases tool stock automatically

##### SearchController
```
Teachers Tab:
  - Query: SearchQuery → TeacherDAO.searchTeachers() → Display results

Tools Tab:
  - Query: SearchQuery → ToolDAO.searchTools() → Display results

Transactions Tab:
  - Query: SearchQuery → TransactionDAO.searchTransactions() → Display results
```
- Multi-tab search interface
- Dynamic filtering in real-time
- Searches across multiple fields

### 3. Model Layer

**Location**: `src/main/java/model/`

#### Responsibility
- Represent data entities from database
- Provide getters/setters for data access
- Contain no business logic (pure data classes)

#### Models

##### User
```java
- id: int (Primary Key)
- username: String (Unique)
- password: String (SHA-256 hash with salt)
```
Represents system administrator

##### Teacher
```java
- id: int (Primary Key)
- teacherId: String (Unique)
- fullName: String
- department: String
- phoneNumber: String
```
Represents educator in system

##### Tool
```java
- id: int (Primary Key)
- toolId: String (Unique)
- toolName: String
- category: String
- quantity: int
```
Represents teaching resource inventory item

##### TransactionRecord
```java
- id: int (Primary Key)
- transactionId: String (Unique)
- teacherId: String (Foreign Key)
- toolId: String (Foreign Key)
- quantityBorrowed: int
- borrowDate: String (ISO 8601)
- returnDate: String (null if not returned)
- status: String ("BORROWED" or "RETURNED")
```
Represents borrowing event lifecycle

### 4. DAO Layer (Data Access Objects)

**Location**: `src/main/java/dao/`

#### Responsibility
- Abstract database operations
- Provide CRUD methods
- Execute SQL queries safely
- Map ResultSet to Model objects
- Handle database exceptions

#### DAO Pattern Benefits
✓ Separates data access from business logic
✓ Enables easy testing with mock DAOs
✓ Centralizes SQL code
✓ Provides consistent interface

#### UserDAO
```java
authenticate(username, password) → User | null
```
- Special DAO for authentication
- Verifies password hash using PasswordUtil

#### TeacherDAO
```java
addTeacher(teacher) → boolean
updateTeacher(teacher) → boolean
deleteTeacher(teacherId) → boolean
getAllTeachers() → List<Teacher>
searchTeachers(query) → List<Teacher>
findByTeacherId(teacherId) → Teacher | null
```

#### ToolDAO
```java
addTool(tool) → boolean
updateTool(tool) → boolean
deleteTool(toolId) → boolean
getAllTools() → List<Tool>
searchTools(query) → List<Tool>
findByToolId(toolId) → Tool | null
getTotalQuantity() → int (for dashboard)
getToolCount() → int (for dashboard)
updateQuantity(toolId, quantity) → boolean
```

#### TransactionDAO
```java
addTransaction(record) → boolean
returnTransaction(transactionId, returnDate) → boolean
getBorrowedTransactions() → List<TransactionRecord>
getAllTransactions() → List<TransactionRecord>
searchTransactions(query) → List<TransactionRecord>
findByTransactionId(transactionId) → TransactionRecord | null
getBorrowedQuantity() → int (for dashboard)
```

### 5. Database Layer

**Location**: `src/main/java/database/`

#### DBConnection (Singleton)
```java
Purpose: Manage single shared SQLite connection

static Connection getConnection()
- Creates new connection if null or closed
- Returns same instance on subsequent calls
- Implements lazy initialization

static closeConnection()
- Safely closes connection if open
- Called on application shutdown
```

**Why Singleton?**
- Reduces overhead of multiple connections
- Ensures consistent database state
- Easier connection lifecycle management

#### DatabaseInit (Factory)
```java
Purpose: Initialize database schema on startup

static void init()
├─ createTable(CREATE_USERS_TABLE)
├─ createTable(CREATE_TEACHERS_TABLE)
├─ createTable(CREATE_TOOLS_TABLE)
├─ createTable(CREATE_TRANSACTIONS_TABLE)
└─ insertDefaultAdmin() [hashed password]

private static void insertDefaultAdmin()
- Username: admin
- Password: admin123 (SHA-256 hashed)
- Uses "INSERT OR IGNORE" for idempotency
```

**Why Factory Pattern?**
- Centralizes schema creation
- Safe to call multiple times (IF NOT EXISTS)
- Seeds initial admin credentials

### 6. Utility Layer

**Location**: `src/main/java/utility/`

#### PasswordUtil (Security)
```java
static String hashPassword(plainPassword)
├─ Generate random 16-byte salt
├─ Apply SHA-256(salt + password)
├─ Return "base64(salt):base64(hash)"
└─ Each password gets unique salt

static boolean verifyPassword(plainPassword, storedHash)
├─ Extract salt from stored hash
├─ Apply SHA-256(salt + plaintext)
├─ Compare with constant-time function
└─ Return true if match (resistant to timing attacks)
```

**Security Features:**
- SHA-256: Cryptographically secure one-way hashing
- Random Salt: Prevents rainbow table attacks
- Constant-Time: Prevents timing attacks
- Base64: Safe database storage

#### Session (State Management)
```java
static User currentUser
- Stores authenticated user throughout app execution
- Null when logged out

static User getCurrentUser()
- Access user from any controller
- Returns null if not logged in

static void setCurrentUser(user)
- Called after successful login
- Makes user available app-wide

static void clear()
- Called on logout
- Removes user information
```

## Data Flow Example: Borrowing a Tool

```
1. User selects teacher, tool, quantity in BorrowController
                    ↓
2. BorrowController validates:
   - Teacher selected
   - Tool selected
   - Quantity > 0 and <= available stock
                    ↓
3. Create TransactionRecord object:
   - transactionId: auto-generated
   - teacherId: from dropdown
   - toolId: from dropdown
   - quantityBorrowed: from input
   - borrowDate: today
   - status: "BORROWED"
                    ↓
4. Call TransactionDAO.addTransaction(record)
   - Executes: INSERT INTO transactions(...) VALUES(...)
   - Returns: true/false
                    ↓
5. If successful, call ToolDAO.updateQuantity(toolId, newQuantity)
   - newQuantity = current - borrowed
   - Executes: UPDATE tools SET quantity = ? WHERE tool_id = ?
                    ↓
6. Display success message
   - Transaction recorded
   - Stock updated
   - Dashboard metrics recalculate
```

## Error Handling Strategy

### Database Errors
```java
try {
    // Database operation
} catch (SQLException e) {
    e.printStackTrace();  // Log error
    return false;         // Fail gracefully
    // Controller displays error to user
}
```

### Input Validation
```java
// In controllers:
if (username.isEmpty() || password.isEmpty()) {
    errorLabel.setText("Fields cannot be empty");
    return;
}

if (borrowQuantity > availableQuantity) {
    errorLabel.setText("Insufficient stock");
    return;
}
```

### Password Verification Errors
```java
if (!PasswordUtil.verifyPassword(inputPassword, storedHash)) {
    // Invalid credentials
    // Try again or locked out (if 3 failures)
}
```

## Design Patterns Used

### 1. MVC (Model-View-Controller)
**Purpose**: Separate concerns for maintainability
- Models: Pure data objects
- Views: FXML layouts
- Controllers: Event handlers and business logic flow

### 2. DAO (Data Access Object)
**Purpose**: Abstract database operations
- Provides consistent interface for data access
- Enables testing with mock objects
- Centralizes SQL code

### 3. Singleton
**Purpose**: Ensure single instance
- DBConnection: One database connection
- Session: Single current user

### 4. Factory
**Purpose**: Create objects systematically
- DatabaseInit: Creates all tables

### 5. Repository
**Purpose**: Collection of domain objects
- DAOs act as repositories for model objects

## Security Considerations

### 1. Password Security
✓ SHA-256 hashing (one-way)
✓ Random salt per password
✓ Constant-time comparison (timing attack resistant)
✓ Base64 encoding for storage

### 2. SQL Injection Prevention
✓ PreparedStatements used everywhere
✓ Parameter binding instead of string concatenation
✓ Example: `preparedStatement.setString(1, username)`

### 3. Session Management
✓ Single user at a time
✓ Session cleared on logout
✓ User info not stored in plain text

### 4. Data Validation
✓ Empty field checks
✓ Quantity >= 0 validation
✓ Unique constraint enforcement

## Performance Considerations

### 1. Connection Management
- Singleton DBConnection: Reuses connection
- Eliminates connection creation overhead

### 2. Query Optimization
- SQL constants defined at class level
- LIKE queries use appropriate indexes
- SUM/COUNT aggregations handled by database

### 3. Data Retrieval
- LazyLoading in tables (only visible rows loaded)
- Search results limited to reasonable size

## Future Enhancements

1. **User Roles**: Admin vs. Teacher logins
2. **Audit Logging**: Track all database modifications
3. **Tool Images**: Store tool photos in inventory
4. **Due Date Alerts**: Notify overdue returns
5. **Email Notifications**: Send confirmation emails
6. **Backup/Recovery**: Automated database backups
7. **Reporting**: Generate PDF reports of transactions
8. **Multi-User**: Support concurrent users with locking
9. **API**: REST API for mobile access
10. **Testing**: Comprehensive unit and integration tests

---

**Last Updated**: January 2025  
**Version**: 1.0.0  
**Status**: Documentation Complete
