# Teaching Tools Management System (TTMS)

## Project Overview

The **Teaching Tools Management System (TTMS)** is a professional desktop application designed to manage teaching tool inventory and facilitate borrowing/returning operations by teachers in an educational institution.
## Group Members                                 id
1.Abenezer Tizazu                               1101/16
2.Beimnet Antehun                               1424/16
3.Haymanot Abere                                2359/16
4.Henok   Abebe                                 0455/15
5.Mikiyas Ermiyas                               0598/15 
6.Dawit Belete                                  0296/15 

### Key Features
- **User Authentication**: Secure login with SHA-256 password hashing
- **Teacher Management**: Add, update, delete, and search teacher records
- **Tool Inventory**: Complete inventory management of teaching tools
- **Borrow/Return System**: Track tool borrowing and returning with automatic stock management
- **Dashboard Analytics**: Real-time metrics for inventory and active borrowing
- **Search & Reporting**: Comprehensive search functionality across all modules


## Project Structure

```
src/
├── main/
│   ├── java/
│   │   ├── controller/          # JavaFX controllers for UI logic
│   │   ├── dao/                 # Data Access Objects for database operations
│   │   ├── database/            # Database initialization and connection
│   │   ├── main/                # Application entry point
│   │   ├── model/               # Data model classes
│   │   └── utility/             # Utility classes (password hashing, session)
│   └── resources/
│       ├── css/                 # Application stylesheets
│       ├── fxml/                # UI layouts
│       ├── icons/               # Application icons
│       └── images/              # Application images
└── test/                        # Unit tests (future)
```

## Installation & Setup

### Prerequisites
Ensure Java 17+ is installed:
```bash
java -version
```

### Building from Source

1. **Clone/Extract the project:**
```bash
cd "path/to/Ap final project 1"
```

2. **Build with Maven:**
```bash
mvn clean package
```

3. **Run the application:**
```bash
mvn javafx:run
```

### Default Credentials

| Field | Value |
|-------|-------|
| Username | `admin` |
| Password | `admin123` |

> **Security Note**: Change the default password immediately after first login in a production environment.

## Module Descriptions

### 1. Dashboard
- **Purpose**: Central hub with system overview
- **Features**:
  - Total tools in inventory
  - Currently borrowed tools count
  - Available tools count
  - Navigation buttons to all modules

### 2. Teacher Management
- **Purpose**: Manage teacher records in the system
- **Operations**:
  - Add new teachers with ID, name, department, phone
  - Update teacher information
  - Delete teacher records
  - Search by teacher ID or name
- **Validation**: Prevents duplicate teacher IDs

### 3. Tool Management
- **Purpose**: Maintain teaching tools inventory
- **Operations**:
  - Add new tools with ID, name, category, quantity
  - Update tool details and stock quantity
  - Delete tools from inventory
  - Search by tool name or category
- **Validation**: Prevents negative quantities

### 4. Borrow Module
- **Purpose**: Record tool borrowing transactions
- **Process**:
  1. Select teacher from dropdown
  2. Select tool from dropdown
  3. Enter quantity to borrow
  4. Confirm borrow (automatically decreases stock)
  5. Transaction recorded with date and status
- **Validation**: Ensures sufficient stock before borrow

### 5. Return Module
- **Purpose**: Record tool returning transactions
- **Process**:
  1. View list of currently borrowed tools
  2. Select tool to return
  3. Confirm return (automatically increases stock)
  4. Transaction updated with return date
- **Validation**: Only shows tools still marked as BORROWED

### 6. Search Module
- **Purpose**: Comprehensive search across all data
- **Features**:
  - **Teachers Tab**: Search by teacher ID or name
  - **Tools Tab**: Search by tool name or category
  - **Transactions Tab**: Search by transaction ID, teacher, or tool
  - Dynamic filtering with real-time results

## Database Schema

### Users Table
```sql
CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT UNIQUE NOT NULL,
    password TEXT NOT NULL
);
```
- Stores system administrator login credentials
- Password stored as SHA-256 hash with salt

### Teachers Table
```sql
CREATE TABLE teachers (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    teacher_id TEXT UNIQUE NOT NULL,
    full_name TEXT NOT NULL,
    department TEXT NOT NULL,
    phone TEXT NOT NULL
);
```
- Stores teacher information
- `teacher_id` must be unique

### Tools Table
```sql
CREATE TABLE tools (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    tool_id TEXT UNIQUE NOT NULL,
    tool_name TEXT NOT NULL,
    category TEXT NOT NULL,
    quantity INTEGER NOT NULL
);
```
- Stores tool inventory
- `quantity` tracks available stock
- `tool_id` must be unique

### Transactions Table
```sql
CREATE TABLE transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    transaction_id TEXT UNIQUE NOT NULL,
    teacher_id TEXT NOT NULL,
    tool_id TEXT NOT NULL,
    quantity_borrowed INTEGER NOT NULL,
    borrow_date TEXT NOT NULL,
    return_date TEXT,
    status TEXT NOT NULL
);
```
- Records all borrow/return operations
- Status: "BORROWED" (active) or "RETURNED" (completed)
- `return_date` is NULL until tool is returned

## Architecture & Design Patterns

### MVC (Model-View-Controller)
The application follows the MVC pattern:
- **Models**: Plain Java classes representing data entities
- **Views**: FXML files defining the user interface
- **Controllers**: JavaFX controller classes handling user interactions

### DAO (Data Access Object)
- Separates database logic from business logic
- Each model has a corresponding DAO for database operations
- Uses PreparedStatements to prevent SQL injection

### Singleton Pattern
- `DBConnection`: Manages single shared database connection
- `Session`: Stores current user information application-wide

### Factory Pattern
- `DatabaseInit`: Creates database schema on application startup

## Security Features

### Password Security
1. **SHA-256 Hashing**: Cryptographically strong one-way hashing
2. **Random Salt**: 16-byte random salt per password prevents rainbow table attacks
3. **Constant-Time Comparison**: Timing attack resistant verification
4. **Base64 Encoding**: Safe storage format for salted hashes

### Database Security
- **PreparedStatements**: Prevents SQL injection attacks
- **SQLite**: Local database eliminates network exposure
- **Unique Constraints**: Prevents duplicate critical identifiers

### Session Management
- Single authenticated user per application instance
- Session cleared on logout
- User information accessible across modules

## User Guide

### First Login
1. Launch the application with `mvn javafx:run`
2. Enter credentials: admin / admin123
3. Click "Login" button
4. Dashboard loads showing system overview

### Adding a Teacher
1. From Dashboard, click "Teacher Management"
2. Click "Add New Teacher"
3. Fill in: Teacher ID, Full Name, Department, Phone
4. Click "Save" button
5. Teacher appears in table

### Borrowing a Tool
1. From Dashboard, click "Borrow Tool"
2. Select teacher from dropdown
3. Select tool from dropdown
4. Enter quantity to borrow
5. Click "Borrow" button
6. Transaction recorded, stock updated

### Returning a Tool
1. From Dashboard, click "Return Tool"
2. Select borrowed tool from list
3. Click "Return" button
4. Tool marked as returned, stock updated

### Searching
1. From Dashboard, click "Search"
2. Select appropriate tab (Teachers/Tools/Transactions)
3. Enter search query
4. Results display in real-time

## API Documentation

See [API_DOCS.md](API_DOCS.md) for detailed DAO method documentation.

## Development Guide

See [ARCHITECTURE.md](ARCHITECTURE.md) for technical architecture details.

## Testing

Manual testing can be performed by:
1. Running the application with `mvn javafx:run`
2. Testing each module's CRUD operations
3. Verifying dashboard metrics update correctly
4. Testing borrow/return stock management
5. Testing search across all modules

## Troubleshooting

### Application Won't Start
- **Issue**: "Cannot find or load main class"
- **Solution**: Ensure Java 17+ is installed and JAVA_HOME is set
- **Check**: Run `java -version` to verify

### Database File Not Found
- **Issue**: Application tries to create `ttms.db` in wrong location
- **Solution**: Check working directory when launching application
- **Location**: `ttms.db` created in project root directory

### Password Hashing Errors
- **Issue**: "SHA-256 algorithm not available"
- **Solution**: Ensure JDK (not JRE) is installed with full crypto support

## Contributing

### Code Style
- Use meaningful variable and method names
- Add comments explaining business logic
- Follow Java naming conventions

### Adding New Features
1. Add model class if new entity needed
2. Create DAO for database operations
3. Create/update controller for UI logic
4. Add FXML for new screens if needed
5. Test thoroughly before committing

## License

This project is created for educational purposes.

## Contact & Support

For issues or questions about the system, contact the development team or your system administrator.

---

**Last Updated**: May 2026
**Version**: 1.0.0  
**Status**: Production Ready
