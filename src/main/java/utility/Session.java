package utility;

import model.User;

/**
 * Session utility for managing the currently logged-in user throughout the application.
 *
 * Purpose:
 * - Stores the authenticated user information after successful login
 * - Makes the current user available across all controllers and modules
 * - Provides a central place to clear user data on logout
 *
 * This is a singleton-like utility that maintains application-wide state
 * for the logged-in user. All modules can access the current user via
 * Session.getCurrentUser() to determine who is using the system and
 * personalize the experience.
 *
 * Usage:
 *   // After successful login:
 *   Session.setCurrentUser(user);
 *
 *   // Access user info in any controller:
 *   User user = Session.getCurrentUser();
 *
 *   // On logout:
 *   Session.clear();
 */
public class Session {

    /**
     * Stores the currently authenticated User.
     * Null when no user is logged in.
     */
    private static User currentUser;

    /**
     * Private constructor to prevent instantiation.
     * This class uses only static methods (utility class pattern).
     */
    private Session() {
        // Private constructor for utility class
    }

    /**
     * Gets the currently logged-in user.
     *
     * @return the User object if logged in, null if no user is authenticated
     */
    public static User getCurrentUser() {
        return currentUser;
    }

    /**
     * Sets the current logged-in user.
     *
     * Typically called after successful login authentication.
     * Stores the user information for application-wide access.
     *
     * @param user the User to set as current (null to clear)
     */
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Clears the current user session.
     *
     * Typically called on logout to remove user information and prepare
     * for the next login. Should be called before navigating back to the login screen.
     */
    public static void clear() {
        currentUser = null;
    }
}
