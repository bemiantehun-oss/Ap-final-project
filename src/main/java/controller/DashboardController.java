package controller;

import dao.ToolDAO;
import dao.TransactionDAO;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import model.User;
import utility.Session;

import java.io.IOException;
import java.util.Optional;

public class DashboardController {

    private static DashboardController instance;

    @FXML
    public Label welcomeLabel;

    @FXML
    public Label totalToolsLabel;

    @FXML
    public Label borrowedToolsLabel;

    @FXML
    public Label availableToolsLabel;
    
    @FXML
    public StackPane centerPane;

    private final ToolDAO toolDAO = new ToolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    @FXML
    public void initialize() {
        System.out.println("DashboardController initialize() called");
        
        // Use Platform.runLater to ensure FXML fields are injected
        Platform.runLater(() -> {
            try {
                System.out.println("=== Dashboard Initialization ===");
                System.out.println("welcomeLabel is null: " + (welcomeLabel == null));
                System.out.println("totalToolsLabel is null: " + (totalToolsLabel == null));
                System.out.println("borrowedToolsLabel is null: " + (borrowedToolsLabel == null));
                System.out.println("availableToolsLabel is null: " + (availableToolsLabel == null));
                
                if (welcomeLabel == null || totalToolsLabel == null || borrowedToolsLabel == null || availableToolsLabel == null) {
                    System.out.println("CRITICAL ERROR: One or more FXML fields are not injected!");
                    System.out.println("This usually means the FXML file is not properly configured");
                    return;
                }
                instance = DashboardController.this;
                
                User currentUser = Session.getCurrentUser();
                if (currentUser != null) {
                    welcomeLabel.setText("Welcome, " + currentUser.getUsername());
                    System.out.println("✓ User set: " + currentUser.getUsername());
                } else {
                    System.out.println("WARNING: No user in session!");
                    welcomeLabel.setText("Welcome, Guest");
                }
                
                updateMetrics();
                System.out.println("✓ Dashboard initialized successfully");
                System.out.println("===========================");
                
            } catch (Exception e) {
                System.out.println("ERROR in Dashboard initialize: " + e.getClass().getName() + " - " + e.getMessage());
                e.printStackTrace();
                if (welcomeLabel != null) {
                    welcomeLabel.setText("Welcome");
                }
            }
        });
    }

    private void updateMetrics() {
        try {
            System.out.println("Updating metrics...");
            int toolCount = toolDAO.getToolCount();
            int borrowedQty = transactionDAO.getBorrowedQuantity();
            int totalQty = toolDAO.getTotalQuantity();
            
            System.out.println("Tool Count: " + toolCount + ", Borrowed: " + borrowedQty + ", Total: " + totalQty);
            
            totalToolsLabel.setText(String.valueOf(toolCount));
            borrowedToolsLabel.setText(String.valueOf(borrowedQty));
            availableToolsLabel.setText(String.valueOf(totalQty));
            
            System.out.println("Metrics updated successfully");
        } catch (Exception e) {
            System.out.println("Error updating metrics: " + e.getMessage());
            e.printStackTrace();
            totalToolsLabel.setText("0");
            borrowedToolsLabel.setText("0");
            availableToolsLabel.setText("0");
        }
    }

    @FXML
    private void handleTeachersAction() {
        loadModuleIntoCenter("/fxml/TeacherManagement.fxml");
    }

    @FXML
    private void handleToolsAction() {
        loadModuleIntoCenter("/fxml/ToolManagement.fxml");
    }

    @FXML
    private void handleBorrowAction() {
        loadModuleIntoCenter("/fxml/Borrow.fxml");
    }

    @FXML
    private void handleReturnAction() {
        loadModuleIntoCenter("/fxml/Return.fxml");
    }

    @FXML
    private void handleSearchAction() {
        loadModuleIntoCenter("/fxml/Search.fxml");
    }

    @FXML
    private void handleCardMouseEntered(MouseEvent event) {
        ((Node) event.getSource()).setStyle(
                "-fx-cursor: hand; -fx-background-color: #DCEEFF; -fx-border-color: #0D47A1; "
                        + "-fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8;"
        );
    }

    @FXML
    private void handleCardMouseExited(MouseEvent event) {
        ((Node) event.getSource()).setStyle(
                "-fx-cursor: hand; -fx-background-color: #FFFFFF; -fx-border-color: #1E88E5; "
                        + "-fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8;"
        );
    }

    @FXML
    private void handleLogoutAction() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout Confirmation");
        alert.setHeaderText("Are you sure?");
        alert.setContentText("Are you sure you want to logout?");
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Session.clear();
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Login.fxml"));
                Parent loginRoot = loader.load();
                Stage stage = (Stage) centerPane.getScene().getWindow();
                Scene scene = new Scene(loginRoot);
                scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
                stage.setScene(scene);
                stage.setTitle("TTMS Login");
            } catch (IOException e) {
                showAlert("Error", "Failed to load login screen: " + e.getMessage());
            }
        }
    }

    /**
     * Load an FXML module into the center pane
     */
    public static void refreshMetrics() {
        if (instance != null) {
            Platform.runLater(instance::updateMetrics);
        }
    }

    private void loadModuleIntoCenter(String fxmlResource) {
        try {
            System.out.println("Loading module: " + fxmlResource);
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlResource));
            Parent moduleRoot = loader.load();
            
            centerPane.getChildren().clear();
            centerPane.getChildren().add(moduleRoot);
            System.out.println("Module loaded successfully: " + fxmlResource);
        } catch (IOException e) {
            System.out.println("Error loading module: " + e.getMessage());
            e.printStackTrace();
            showAlert("Error", "Failed to load module: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Unexpected error loading module: " + e.getMessage());
            e.printStackTrace();
            showAlert("Error", "Unexpected error: " + e.getMessage());
        }
    }
    
    /**
     * Show an alert dialog
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
