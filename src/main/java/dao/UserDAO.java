package dao;

import database.DBConnection;
import model.User;
import utility.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * DAO for user authentication operations.
 * Handles secure login verification with password hashing.
 */
public class UserDAO {

    private static final String AUTHENTICATE_SQL = "SELECT id, username, password FROM users WHERE username = ?";
    private static final String UPDATE_PASSWORD_SQL = "UPDATE users SET password = ? WHERE username = ?";

    /**
     * Authenticates a user by verifying their username and password.
     * Uses secure hash comparison to prevent timing attacks.
     *
     * Accepts both:
     * - hashed passwords stored in the format salt:hash
     * - older plain-text passwords stored directly in the database
     *
     * If a plain-text password is detected and matches, it is upgraded to a secure hash.
     *
     * @param username the username to authenticate
     * @param password the plaintext password to verify
     * @return User object if authentication succeeds, null otherwise
     */
    public User authenticate(String username, String password) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(AUTHENTICATE_SQL)) {
            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    int id = resultSet.getInt("id");
                    String user = resultSet.getString("username");
                    String storedHash = resultSet.getString("password");

                    System.out.println("DEBUG: Authenticating user: " + username);
                    System.out.println("DEBUG: Stored hash: " + storedHash);

                    if (PasswordUtil.verifyPassword(password, storedHash)) {
                        System.out.println("DEBUG: Password verification successful");
                        return new User(id, user, password);
                    }

                    if (isPlainTextPassword(storedHash) && storedHash.equals(password)) {
                        System.out.println("DEBUG: Plain text password matched, upgrading to hash");
                        String hashedPassword = PasswordUtil.hashPassword(password);
                        upgradePasswordHash(connection, username, hashedPassword);
                        return new User(id, user, password);
                    }

                    System.out.println("DEBUG: Password verification failed");
                } else {
                    System.out.println("DEBUG: User not found: " + username);
                }
            }
        } catch (SQLException exception) {
            System.out.println("DEBUG: SQL Exception: " + exception.getMessage());
            exception.printStackTrace();
        }
        return null;
    }

    private boolean isPlainTextPassword(String storedPassword) {
        return storedPassword != null && !storedPassword.contains(":");
    }

    private void upgradePasswordHash(Connection connection, String username, String hashedPassword) throws SQLException {
        try (PreparedStatement updateStatement = connection.prepareStatement(UPDATE_PASSWORD_SQL)) {
            updateStatement.setString(1, hashedPassword);
            updateStatement.setString(2, username);
            updateStatement.executeUpdate();
        }
    }
}
