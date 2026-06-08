package controller;

import dao.ToolDAO;
import dao.TransactionDAO;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import controller.DashboardController;
import model.Tool;

import java.io.IOException;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.util.Optional;

public class ToolManagementController {

    @FXML
    private TextField toolIdField;

    @FXML
    private TextField toolNameField;

    @FXML
    private TextField categoryField;

    @FXML
    private TextField quantityField;

    @FXML
    private TextField searchField;

    @FXML
    private Label toolMessageLabel;

    @FXML
    private TableView<Tool> toolTable;

    @FXML
    private TableColumn<Tool, String> toolIdColumn;

    @FXML
    private TableColumn<Tool, String> toolNameColumn;

    @FXML
    private TableColumn<Tool, String> categoryColumn;

    @FXML
    private TableColumn<Tool, Integer> quantityColumn;
    
    @FXML
    private TableColumn<Tool, String> statusColumn;

    private final ToolDAO toolDAO = new ToolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    @FXML
    public void initialize() {
        toolIdColumn.setCellValueFactory(new PropertyValueFactory<>("toolId"));
        toolNameColumn.setCellValueFactory(new PropertyValueFactory<>("toolName"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        statusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getQuantity() > 0 ? "Available" : "Not Available"));

        toolIdField.setEditable(false);
        toolIdField.setPromptText("Auto-generated");

        // Add text filter to toolNameField to accept only letters and spaces
        toolNameField.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.isEmpty() || newText.matches("[a-zA-Z\\s]*")) {
                return change;
            }
            return null;
        }));

        // Add text filter to categoryField to accept only letters and spaces
        categoryField.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.isEmpty() || newText.matches("[a-zA-Z\\s]*")) {
                return change;
            }
            return null;
        }));

        toolTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                populateForm(newSelection);
            }
        });

        loadTools();
    }

    @FXML
    private void handleAddTool() {
        toolMessageLabel.setText("");
        String toolId = generateToolId();
        String toolName = toolNameField.getText().trim();
        String category = categoryField.getText().trim();
        String quantityText = quantityField.getText().trim();

        if (toolName.isEmpty() || category.isEmpty() || quantityText.isEmpty()) {
            toolMessageLabel.setText("Please complete all tool fields (Name, Category, Quantity).");
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityText);
            if (quantity < 0) {
                toolMessageLabel.setText("Quantity cannot be negative.");
                return;
            }
        } catch (NumberFormatException exception) {
            toolMessageLabel.setText("Quantity must be a number.");
            return;
        }

        boolean success = toolDAO.addTool(new Tool(0, toolId, toolName, category, quantity));
        if (success) {
            loadTools();
            clearForm();
            DashboardController.refreshMetrics();
            toolMessageLabel.setText("Tool added successfully.");
            showSuccessAlert("Success", "Tool \"" + toolName + "\" added successfully with ID: " + toolId);
        } else {
            toolMessageLabel.setText("Unable to add tool.");
            showErrorAlert("Error", "Unable to add tool. Please try again.");
        }
    }

    @FXML
    private void handleUpdateTool() {
        toolMessageLabel.setText("");
        Tool selected = toolTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            toolMessageLabel.setText("Select a tool to update.");
            return;
        }

        String toolName = toolNameField.getText().trim();
        String category = categoryField.getText().trim();
        String quantityText = quantityField.getText().trim();

        if (toolName.isEmpty() || category.isEmpty() || quantityText.isEmpty()) {
            toolMessageLabel.setText("Please complete all tool fields.");
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityText);
            if (quantity < 0) {
                toolMessageLabel.setText("Quantity cannot be negative.");
                return;
            }
        } catch (NumberFormatException exception) {
            toolMessageLabel.setText("Quantity must be a number.");
            return;
        }

        selected.setToolName(toolName);
        selected.setCategory(category);
        selected.setQuantity(quantity);

        boolean success = toolDAO.updateTool(selected);
        if (success) {
            loadTools();
            DashboardController.refreshMetrics();
            toolMessageLabel.setText("Tool updated successfully.");
            showSuccessAlert("Success", "Tool updated successfully.");
        } else {
            toolMessageLabel.setText("Unable to update tool.");
            showErrorAlert("Error", "Unable to update tool. Please try again.");
        }
    }

    @FXML
    private void handleDeleteTool() {
        toolMessageLabel.setText("");
        Tool selected = toolTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            toolMessageLabel.setText("Select a tool to delete.");
            showErrorAlert("No Selection", "Please select a tool to delete.");
            return;
        }

        // Check if tool has active borrowed items
        int activeBorrows = transactionDAO.countActiveBorrowsByTool(selected.getToolId());
        if (activeBorrows > 0) {
            String message = "Cannot delete tool - " + activeBorrows + " unit(s) still borrowed.";
            toolMessageLabel.setText(message);
            showErrorAlert("Cannot Delete", message + "\n\nPlease ensure all borrowed units are returned before deleting this tool.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Tool");
        confirm.setContentText("Are you sure you want to delete tool '" + selected.getToolName() + "'?");
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isEmpty() || res.get() != ButtonType.OK) return;

        boolean success = toolDAO.deleteTool(selected.getToolId());
        if (success) {
            loadTools();
            clearForm();
            DashboardController.refreshMetrics();
            toolMessageLabel.setText("Tool deleted successfully.");
            showSuccessAlert("Success", "Tool deleted successfully.");
        } else {
            toolMessageLabel.setText("Unable to delete tool.");
            showErrorAlert("Error", "Unable to delete tool. Please try again.");
        }
    }

    @FXML
    private void handleSearchTool() {
        toolMessageLabel.setText("");
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            loadTools();
            return;
        }
        List<Tool> tools = toolDAO.searchTools(query);
        tools.sort((t1, t2) -> extractNumber(t1.getToolId()) - extractNumber(t2.getToolId()));
        toolTable.setItems(FXCollections.observableArrayList(tools));
    }

    @FXML
    private void handleClearForm() {
        toolTable.getSelectionModel().clearSelection();
        clearForm();
    }

    @FXML
    private void loadTools() {
        List<Tool> tools = toolDAO.getAllTools();
        tools.sort((t1, t2) -> extractNumber(t1.getToolId()) - extractNumber(t2.getToolId()));
        toolTable.setItems(FXCollections.observableArrayList(tools));
    }

    private int extractNumber(String toolId) {
        if (toolId != null && toolId.matches("TL-\\d+")) {
            return Integer.parseInt(toolId.substring(3));
        }
        return 0;
    }

    private void populateForm(Tool tool) {
        toolIdField.setText(tool.getToolId());
        toolNameField.setText(tool.getToolName());
        categoryField.setText(tool.getCategory());
        quantityField.setText(String.valueOf(tool.getQuantity()));
    }

    private void clearForm() {
        toolIdField.clear();
        toolNameField.clear();
        categoryField.clear();
        quantityField.clear();
    }

    private String generateToolId() {
        // Get all IDs (including deleted) to find the maximum
        List<String> allToolIds = toolDAO.getAllToolIds();
        
        // Get only active IDs to determine which are in use
        List<String> activeToolIds = toolDAO.getActiveToolIds();
        
        // Collect active numeric IDs
        java.util.Set<Integer> activeIds = new java.util.HashSet<>();
        int maxId = 100; // Start from 100 as base, so first ID will be 101
        
        // Process all IDs to find the maximum
        for (String toolId : allToolIds) {
            if (toolId != null) {
                int number = 0;
                if (toolId.matches("TL-\\d+")) {
                    number = Integer.parseInt(toolId.substring(3));
                } else if (toolId.matches("\\d+")) {
                    number = Integer.parseInt(toolId);
                } else {
                    continue;
                }
                maxId = Math.max(maxId, number);
            }
        }
        
        // Process only active IDs to track which are currently in use
        for (String toolId : activeToolIds) {
            if (toolId != null) {
                int number = 0;
                if (toolId.matches("TL-\\d+")) {
                    number = Integer.parseInt(toolId.substring(3));
                } else if (toolId.matches("\\d+")) {
                    number = Integer.parseInt(toolId);
                } else {
                    continue;
                }
                activeIds.add(number);
            }
        }
        
        // Find the first gap in the sequence starting from 101 (reuse deleted tool IDs)
        for (int i = 101; i <= maxId; i++) {
            if (!activeIds.contains(i)) {
                return "TL-" + i;
            }
        }
        
        // If no gaps found, use the next sequential ID (always >= 101)
        return "TL-" + (maxId + 1);
    }

    private void showSuccessAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void handleBackToDashboard() {
        loadScreen("/fxml/Dashboard.fxml", "Dashboard");
    }

    private void loadScreen(String resource, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) toolTable.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle(title);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }
}
