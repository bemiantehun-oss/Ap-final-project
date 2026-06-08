# TTMS Security Documentation

## Security Overview

The Teaching Tools Management System implements multiple layers of security to protect data integrity, prevent unauthorized access, and maintain system stability.

---

## Password Security

### 1. Hashing Algorithm: SHA-256

**What**: Cryptographically secure one-way hashing function
**Why**: Passwords cannot be reversed back to plaintext even if database is stolen

**Process**:
```
Plaintext: "admin123"
  ↓
SHA-256 Hash: [256-bit output]
  ↓
Base64 Encode: "x3n2K9w5..."
```

**Properties**:
- One-way: Cannot reverse to plaintext
- Deterministic: Same input always produces same output
- Avalanche: Small input change produces completely different output
- Fast: Efficient for verification

### 2. Random Salt

**What**: Random 16-byte value generated for each password

**Why**: Prevents rainbow table and dictionary attacks

**Process**:
```
Salt: [16 random bytes]
  ↓
Combine: Salt + Plaintext
  ↓
SHA-256 Hash
  ↓
Encode: "base64(salt):base64(hash)"
```

**Storage Format**: `base64EncodedSalt:base64EncodedHash`

**Example**:
```
Input Password: "admin123"
Random Salt Generated: [16 bytes of random data]
Stored in Database: "Aj3k2J9x....:Z7m9q2K5...."

If same password used again:
New Random Salt Generated: [16 different bytes]
Stored in Database: "Lp5n3q9K....:A8c4d6F2...."

Same password = Different hashes (due to different salts)
```

### 3. Constant-Time Comparison

**What**: Compare password hashes without revealing match position

**Why**: Prevents timing attacks

**How It Works**:
```
Normal comparison (vulnerable):
if (password1[0] == password2[0]) {  // Returns quickly if mismatch
    if (password1[1] == password2[1]) {  // Takes longer if more matches
        ...
    }
}
Result: Attacker can infer password by measuring response time

Constant-time comparison (secure):
int result = 0;
for (int i = 0; i < length; i++) {
    result |= password1[i] ^ password2[i];
}
return result == 0;
Result: Always takes same time regardless of where difference occurs
```

**Why Timing Attacks Matter**:
An attacker could infer the correct password byte-by-byte:
1. Try "a" - if response faster, might be correct first byte
2. Try "aA" - if response faster, might be correct second byte
3. Continue until full password discovered

### 4. Implementation Details

**File**: `src/main/java/utility/PasswordUtil.java`

**Method: hashPassword()**
```java
public static String hashPassword(String plainPassword) {
    // 1. Generate random salt
    byte[] salt = generateSalt();  // 16 random bytes
    
    // 2. Hash password with salt
    byte[] hashedPassword = hashWithSalt(plainPassword, salt);
    
    // 3. Encode to Base64 for database storage
    String saltBase64 = Base64.getEncoder().encodeToString(salt);
    String hashBase64 = Base64.getEncoder().encodeToString(hashedPassword);
    
    // 4. Return combined format
    return saltBase64 + ":" + hashBase64;
}
```

**Method: verifyPassword()**
```java
public static boolean verifyPassword(String plainPassword, String storedHash) {
    // 1. Extract salt and hash
    String[] parts = storedHash.split(":");
    byte[] salt = Base64.getDecoder().decode(parts[0]);
    byte[] storedHashBytes = Base64.getDecoder().decode(parts[1]);
    
    // 2. Hash plaintext with extracted salt
    byte[] computedHashBytes = hashWithSalt(plainPassword, salt);
    
    // 3. Compare with constant-time function
    return constantTimeEquals(storedHashBytes, computedHashBytes);
}
```

### 5. Default Admin Credentials

**Location**: `src/main/java/database/DatabaseInit.java`

```java
private static void insertDefaultAdmin(Connection connection) {
    String insertAdmin = "INSERT OR IGNORE INTO users(username,password) VALUES(?,?)";
    try (PreparedStatement preparedStatement = connection.prepareStatement(insertAdmin)) {
        preparedStatement.setString(1, "admin");
        // Password is hashed using SHA-256 with random salt
        preparedStatement.setString(2, PasswordUtil.hashPassword("admin123"));
        preparedStatement.executeUpdate();
    }
}
```

**Important**: Default password `admin123` is hashed with random salt on first application startup.

**First Startup**: 
- Application initializes database
- Creates users table
- Calls insertDefaultAdmin()
- Hashes "admin123" with new random salt
- Stores hashed value in database
- Plain password never stored

---

## SQL Injection Prevention

### 1. PreparedStatements (Parameterized Queries)

**What**: Separate SQL structure from user data

**Vulnerable (Don't Do This)**:
```java
String query = "SELECT * FROM users WHERE username = '" + username + "'";
Statement stmt = connection.createStatement();
ResultSet rs = stmt.executeQuery(query);
// If username = "admin' OR '1'='1", returns all users!
```

**Secure (What We Do)**:
```java
String query = "SELECT * FROM users WHERE username = ?";
PreparedStatement stmt = connection.prepareStatement(query);
stmt.setString(1, username);  // User data bound as parameter
ResultSet rs = stmt.executeQuery();
// Even if username = "admin' OR '1'='1", it's treated as literal string
```

### 2. Implementation in DAOs

All DAO methods use PreparedStatements:

**TeacherDAO Example**:
```java
private static final String INSERT_TEACHER_SQL = 
    "INSERT INTO teachers(teacher_id, full_name, department, phone) VALUES(?,?,?,?)";

public boolean addTeacher(Teacher teacher) {
    try (Connection connection = DBConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(INSERT_TEACHER_SQL)) {
        statement.setString(1, teacher.getTeacherId());      // Parameter 1
        statement.setString(2, teacher.getFullName());       // Parameter 2
        statement.setString(3, teacher.getDepartment());     // Parameter 3
        statement.setString(4, teacher.getPhoneNumber());    // Parameter 4
        return statement.executeUpdate() > 0;
    }
}
```

### 3. SQL Injection Attack Examples (All Blocked)

**Attack 1**: Bypass authentication
```
Username: admin' OR '1'='1
Would attempt: SELECT * FROM users WHERE username = 'admin' OR '1'='1'
With PreparedStatement: Treats entire string as literal username
Result: No user found (safely fails)
```

**Attack 2**: Delete data
```
Username: '; DROP TABLE users; --
Would attempt: DELETE FROM users WHERE username = ''; DROP TABLE users; --'
With PreparedStatement: Treated as literal username
Result: No user found (safely fails)
```

**Attack 3**: Union-based injection
```
Tool Name: projector' UNION SELECT password FROM users --
With PreparedStatement: Treated as literal tool name
Result: Safely inserted or fails unique constraint
```

---

## Database Security

### 1. Unique Constraints

**Purpose**: Enforce business rules at database level

**Constraints**:
```sql
CREATE TABLE users (
    username TEXT UNIQUE NOT NULL,    -- One user per username
    ...
);

CREATE TABLE teachers (
    teacher_id TEXT UNIQUE NOT NULL,  -- One teacher per ID
    ...
);

CREATE TABLE tools (
    tool_id TEXT UNIQUE NOT NULL,     -- One tool per ID
    ...
);

CREATE TABLE transactions (
    transaction_id TEXT UNIQUE NOT NULL,  -- One transaction per ID
    ...
);
```

**Benefits**:
- Duplicate entries prevented at database level
- Automatic enforcement (no application code needed)
- Immediate feedback if violated

### 2. Foreign Key Relationships

**Planned Future Enhancement**: Add foreign key constraints
```sql
ALTER TABLE transactions 
ADD CONSTRAINT fk_teacher 
FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id);

ALTER TABLE transactions 
ADD CONSTRAINT fk_tool 
FOREIGN KEY (tool_id) REFERENCES tools(tool_id);
```

### 3. Data Validation at Database Level

**Current Implementation**:
```sql
-- Integer quantity cannot be negative at constraint level
-- This should be enforced at application level (currently)
CREATE TABLE tools (
    quantity INTEGER NOT NULL
);
```

**Recommended Enhancement**:
```sql
-- Add CHECK constraint
CREATE TABLE tools (
    quantity INTEGER NOT NULL CHECK (quantity >= 0)
);
```

---

## Input Validation

### 1. Controller-Level Validation

**Location**: Each controller validates before calling DAO

**Example: TeacherManagementController**
```java
private void handleAddTeacher() {
    String teacherId = teacherIdField.getText().trim();
    String fullName = nameField.getText().trim();
    String department = deptField.getText().trim();
    String phone = phoneField.getText().trim();
    
    // Validation 1: Check for empty fields
    if (teacherId.isEmpty() || fullName.isEmpty() || 
        department.isEmpty() || phone.isEmpty()) {
        errorLabel.setText("All fields are required");
        return;
    }
    
    // Validation 2: Check field lengths (prevent buffer overflow)
    if (teacherId.length() > 50 || fullName.length() > 100) {
        errorLabel.setText("Field values too long");
        return;
    }
    
    // Validation 3: Only then call DAO
    TeacherDAO dao = new TeacherDAO();
    if (dao.addTeacher(teacher)) {
        // Success
    }
}
```

**Example: ToolManagementController**
```java
private void handleAddTool() {
    String toolId = toolIdField.getText().trim();
    String toolName = nameField.getText().trim();
    String category = categoryField.getText().trim();
    String quantityStr = quantityField.getText().trim();
    
    // Validation 1: Check for empty fields
    if (toolId.isEmpty() || toolName.isEmpty() || 
        category.isEmpty() || quantityStr.isEmpty()) {
        errorLabel.setText("All fields required");
        return;
    }
    
    // Validation 2: Parse and validate quantity
    int quantity;
    try {
        quantity = Integer.parseInt(quantityStr);
        if (quantity < 0) {
            errorLabel.setText("Quantity cannot be negative");
            return;
        }
    } catch (NumberFormatException e) {
        errorLabel.setText("Quantity must be a number");
        return;
    }
    
    // Validation 3: Create and save
    Tool tool = new Tool();
    tool.setToolId(toolId);
    tool.setToolName(toolName);
    tool.setCategory(category);
    tool.setQuantity(quantity);
    
    ToolDAO dao = new ToolDAO();
    if (dao.addTool(tool)) {
        // Success
    }
}
```

**Example: BorrowController**
```java
private void handleBorrow() {
    // Validation 1: Check selections
    Teacher teacher = teacherCombo.getValue();
    Tool tool = toolCombo.getValue();
    if (teacher == null || tool == null) {
        errorLabel.setText("Select both teacher and tool");
        return;
    }
    
    // Validation 2: Check quantity input
    String quantityStr = quantityField.getText().trim();
    if (quantityStr.isEmpty()) {
        errorLabel.setText("Enter quantity");
        return;
    }
    
    int quantity;
    try {
        quantity = Integer.parseInt(quantityStr);
        if (quantity <= 0) {
            errorLabel.setText("Quantity must be positive");
            return;
        }
    } catch (NumberFormatException e) {
        errorLabel.setText("Quantity must be a number");
        return;
    }
    
    // Validation 3: Check stock availability
    if (quantity > tool.getQuantity()) {
        errorLabel.setText("Insufficient stock (available: " + tool.getQuantity() + ")");
        return;
    }
    
    // Validation 4: Only then proceed with borrow
    // ... create transaction, update stock
}
```

### 2. Validation Summary

| Field | Validation |
|-------|-----------|
| Username | Not empty, unique at DB level |
| Password | At least 6 chars (recommended) |
| Teacher ID | Not empty, unique at DB level |
| Tool ID | Not empty, unique at DB level |
| Quantity | Integer, >= 0, <= available stock |
| Borrow Quantity | > 0, <= available stock |

---

## Session Management

### 1. Single User Session

**Implementation**: `src/main/java/utility/Session.java`

```java
public class Session {
    private static User currentUser;
    
    public static User getCurrentUser() {
        return currentUser;
    }
    
    public static void setCurrentUser(User user) {
        currentUser = user;
    }
    
    public static void clear() {
        currentUser = null;
    }
}
```

### 2. Session Lifecycle

**On Login**:
```java
// LoginController
User user = userDAO.authenticate(username, password);
if (user != null) {
    Session.setCurrentUser(user);  // Store authenticated user
    // Navigate to Dashboard
}
```

**During Usage**:
```java
// Any controller can access current user
User currentUser = Session.getCurrentUser();
if (currentUser == null) {
    // Not logged in - shouldn't happen if navigation is correct
}
```

**On Logout**:
```java
// Any logout handler
Session.clear();  // Remove user from session
// Navigate back to Login screen
```

### 3. Session Security Properties

✓ Single user per application instance
✓ Stored in memory (lost on app restart)
✓ No cookies or tokens needed
✓ Cleared explicitly on logout
✓ Accessible app-wide for personalization

---

## Authentication Flow

### 1. Login Process

```
User Input (username, password)
  ↓
Controller validates inputs not empty
  ↓
UserDAO.authenticate(username, password)
  ├─ Query DB by username only
  ├─ If found, retrieve stored hash
  ├─ Call PasswordUtil.verifyPassword(plaintext, storedHash)
  │  ├─ Extract salt from stored hash
  │  ├─ Hash plaintext with extracted salt
  │  └─ Constant-time compare with stored hash
  ├─ If matches, return User object
  └─ If doesn't match, return null
  ↓
If User returned:
  ├─ Session.setCurrentUser(user)
  ├─ Navigate to Dashboard
  └─ Enable all module buttons
  ↓
If null returned:
  ├─ Display error "Invalid credentials"
  └─ Clear password field, retry
```

### 2. Password Verification Internals

```
Stored Hash Example: "Aj3k2J9x...:Z7m9q2K5...."
                      ↑ Salt      ↑ Hash

User enters: "admin123"
  ↓
Split stored hash by ":"
  ├─ Salt = Base64.decode("Aj3k2J9x...")  → [16 bytes]
  └─ Hash = Base64.decode("Z7m9q2K5...")  → [32 bytes]
  ↓
Compute: SHA256(salt + "admin123")  → [32 bytes]
  ↓
Compare with constant-time function
  ├─ XOR all bytes, accumulate result
  └─ Return result == 0
  ↓
Match → User authenticated
No match → Access denied
```

---

## Threat Mitigation

| Threat | Prevention |
|--------|-----------|
| Brute Force Attack | No rate limiting (future enhancement) |
| Password Exposure | SHA-256 hashing + salt |
| SQL Injection | PreparedStatements |
| Dictionary Attack | Random salt (16 bytes) |
| Timing Attack | Constant-time comparison |
| Unauthorized Access | Session management + authentication |
| Data Loss | Database integrity (unique constraints) |
| Transaction Fraud | Status validation (BORROWED/RETURNED) |

---

## Best Practices for Administrators

### 1. Initial Setup
- [ ] Change default admin password after first login
- [ ] Never share admin credentials
- [ ] Back up database regularly

### 2. User Management
- [ ] Audit teacher and tool records
- [ ] Delete inactive teachers periodically
- [ ] Verify tool quantities regularly

### 3. Transaction Auditing
- [ ] Review borrow/return history
- [ ] Identify overdue returns
- [ ] Reconcile physical inventory with database

### 4. System Security
- [ ] Keep Java and libraries updated
- [ ] Use database in secure location
- [ ] Enable file permissions (read-only for users)
- [ ] Monitor error logs

---

## Future Security Enhancements

1. **Multi-User Support**: 
   - Role-based access control (Admin/Librarian/Teacher)
   - User account creation with password policies
   - Password expiration requirements

2. **Audit Logging**:
   - Log all database modifications (user, timestamp, action)
   - Log login attempts (successful and failed)
   - Generate audit reports

3. **Advanced Authentication**:
   - Multi-factor authentication (MFA)
   - LDAP/Active Directory integration
   - OAuth 2.0 support

4. **Encryption**:
   - Encrypt database file on disk
   - TLS for network communication (if client-server)
   - Encrypt sensitive fields in database

5. **Access Control**:
   - Field-level permissions
   - Row-level security for teachers
   - IP whitelisting for connections

6. **Rate Limiting**:
   - Prevent brute force login attempts
   - Lock accounts after N failed attempts
   - Exponential backoff for retries

---

## Security Testing

### Manual Security Testing Checklist
- [ ] Test SQL injection in search fields
- [ ] Test with special characters in text fields
- [ ] Verify password not displayed in plaintext
- [ ] Test accessing modules without login
- [ ] Verify session cleared on logout
- [ ] Test with negative quantities
- [ ] Test with empty required fields
- [ ] Verify duplicate teacher_id prevented
- [ ] Verify duplicate tool_id prevented
- [ ] Test borrow with insufficient stock

### Automated Security Testing (Future)
```java
// Unit test examples
@Test
public void testSQLInjectionPrevention() {
    String maliciousInput = "'; DROP TABLE users; --";
    assertFalse(teacherDAO.findByTeacherId(maliciousInput) != null);
}

@Test
public void testPasswordHashing() {
    String password = "testPassword123";
    String hash1 = PasswordUtil.hashPassword(password);
    String hash2 = PasswordUtil.hashPassword(password);
    
    // Same password produces different hashes (different salts)
    assertNotEquals(hash1, hash2);
    
    // Both hashes verify correctly
    assertTrue(PasswordUtil.verifyPassword(password, hash1));
    assertTrue(PasswordUtil.verifyPassword(password, hash2));
}

@Test
public void testTimingAttackResistance() {
    String correctHash = PasswordUtil.hashPassword("correct123");
    
    long time1 = measureVerificationTime("wrong1", correctHash);
    long time2 = measureVerificationTime("wrongX", correctHash);
    
    // Times should be very similar (constant-time)
    assertTrue(Math.abs(time1 - time2) < 1000);  // Within 1ms
}
```

---

## Compliance & Standards

- **OWASP Top 10**: Addresses injection, broken auth, exposure
- **NIST Cybersecurity Framework**: Identify, protect, detect, respond, recover
- **CWE Top 25**: Covers SQL injection, weak crypto

---

## Conclusion

The Teaching Tools Management System implements security best practices including:
- ✓ Strong password hashing (SHA-256 + salt)
- ✓ SQL injection prevention (PreparedStatements)
- ✓ Input validation (multi-layer)
- ✓ Session management (single user)
- ✓ Data integrity (unique constraints)
- ✓ Timing attack resistance (constant-time comparison)

These measures protect against common web and desktop application vulnerabilities.

---

**Last Updated**: January 2025  
**Version**: 1.0.0  
**Status**: Security Documentation Complete
