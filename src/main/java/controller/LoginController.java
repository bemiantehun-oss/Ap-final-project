package controller;

import dao.UserDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import model.User;
import utility.Session;

import java.io.IOException;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private CheckBox showPasswordCheckBox;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    private final UserDAO userDAO = new UserDAO();

    /**
     * Initialize the login controller.
     * Sets up enter key support for password field.
     */
    @FXML
    public void initialize() {
        // Allow pressing Enter in password field to trigger login
        passwordField.setOnAction(event -> handleLoginAction(null));
        visiblePasswordField.setOnAction(event -> handleLoginAction(null));
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        System.out.println("LoginController initialized - Enter key support enabled");
    }

    @FXML
    private void handleShowPasswordToggle() {
        boolean showPassword = showPasswordCheckBox.isSelected();
        visiblePasswordField.setVisible(showPassword);
        visiblePasswordField.setManaged(showPassword);
        passwordField.setVisible(!showPassword);
        passwordField.setManaged(!showPassword);

        if (showPassword) {
            visiblePasswordField.requestFocus();
            visiblePasswordField.positionCaret(visiblePasswordField.getText().length());
        } else {
            passwordField.requestFocus();
            passwordField.positionCaret(passwordField.getText().length());
        }
    }

    @FXML
    private void handleLoginAction(ActionEvent event) {
        System.out.println("Login button clicked!");
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        System.out.println("Username: " + username + ", Password: " + (password.isEmpty() ? "empty" : "***"));

        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Login Error", "Username and password are required.");
            System.out.println("Empty credentials");
            return;
        }

        try {
            User authenticatedUser = userDAO.authenticate(username, password);
            if (authenticatedUser != null) {
                System.out.println("Authentication successful for: " + username);
                Session.setCurrentUser(authenticatedUser);
                loadDashboard();
            } else {
                System.out.println("Authentication failed for: " + username);
                showAlert("Login Failed", "Invalid username or password.");
            }
        } catch (Exception e) {
            System.out.println("Login error: " + e.getMessage());
            e.printStackTrace();
            showAlert("Login Error", "An error occurred during login: " + e.getMessage());
        }
    }

    private void loadDashboard() {
        try {
            System.out.println("Loading Dashboard...");

            // Load the Dashboard FXML
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Dashboard.fxml"));
            Parent dashboardRoot = loader.load();
            System.out.println("Dashboard FXML loaded successfully");
            
            // Get the controller to ensure it's fully initialized
            DashboardController dashboardController = loader.getController();
            System.out.println("Dashboard controller retrieved: " + (dashboardController != null ? "SUCCESS" : "FAILED"));

            // Create new stage for Dashboard
            Stage dashboardStage = new Stage();
            Scene scene = new Scene(dashboardRoot);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            dashboardStage.setScene(scene);
            dashboardStage.setTitle("TTMS Dashboard");
            dashboardStage.setWidth(900);
            dashboardStage.setHeight(600);

            // Get the login stage and close it
            Stage loginStage = (Stage) usernameField.getScene().getWindow();
            loginStage.close();

            // Show the dashboard
            dashboardStage.show();
            System.out.println("Dashboard stage opened successfully");

        } catch (IOException exception) {
            System.out.println("Error loading Dashboard: " + exception.getMessage());
            exception.printStackTrace();
            showAlert("Error", "Failed to load dashboard: " + exception.getMessage());
        } catch (Exception e) {
            System.out.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
            showAlert("Error", "Unexpected error: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
