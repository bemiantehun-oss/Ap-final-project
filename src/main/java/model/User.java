package model;

/**
 * Model class representing a User in the Teaching Tools Management System.
 *
 * A User is a system administrator who can:
 * - Log in to the application
 * - Manage teachers
 * - Manage tools inventory
 * - Manage borrowing and returning of tools
 *
 * User credentials are stored securely with SHA-256 hashing and salt.
 */
public class User {

    private int id;                 // Unique database identifier
    private String username;        // Unique login username
    private String password;        // Password (stored as SHA-256 hash in database)

    /**
     * No-argument constructor for creating an empty User object.
     */
    public User() {
    }

    /**
     * Constructor to create a User with all required fields.
     *
     * @param id the database identifier
     * @param username the login username
     * @param password the password (hashed when stored in database)
     */
    public User(int id, String username, String password) {
        this.id = id;
        this.username = username;
        this.password = password;
    }

    /**
     * Gets the user's database identifier.
     *
     * @return the unique database ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the user's database identifier.
     *
     * @param id the unique database ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets the user's login username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the user's login username.
     *
     * @param username the username to set
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Gets the user's password.
     * Note: This is typically the hashed password from the database.
     *
     * @return the password hash
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the user's password.
     *
     * @param password the password to set
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
