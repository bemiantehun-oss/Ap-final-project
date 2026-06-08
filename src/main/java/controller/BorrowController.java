package controller;

import dao.TeacherDAO;
import dao.ToolDAO;
import dao.TransactionDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import model.Teacher;
import model.Tool;
import model.TransactionRecord;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.scene.control.Alert;

public class BorrowController {

    @FXML
    private ComboBox<String> teacherIdComboBox;

    @FXML
    private ComboBox<String> toolIdComboBox;

    @FXML
    private TextField quantityField;

    @FXML
    private Label borrowMessageLabel;

    @FXML
    private TableView<TransactionRecord> transactionTable;

    @FXML
    private TableColumn<TransactionRecord, String> transactionIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> borrowTeacherIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> borrowToolIdColumn;

    @FXML
    private TableColumn<TransactionRecord, Integer> borrowQuantityColumn;

    @FXML
    private TableColumn<TransactionRecord, String> borrowDateColumn;

    @FXML
    private TableColumn<TransactionRecord, String> borrowStatusColumn;

    private final TeacherDAO teacherDAO = new TeacherDAO();
    private final ToolDAO toolDAO = new ToolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    @FXML
    public void initialize() {
        transactionIdColumn.setCellValueFactory(new PropertyValueFactory<>("transactionId"));
        borrowTeacherIdColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        borrowToolIdColumn.setCellValueFactory(new PropertyValueFactory<>("toolId"));
        borrowQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantityBorrowed"));
        borrowDateColumn.setCellValueFactory(new PropertyValueFactory<>("borrowDate"));
        borrowStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));

        loadSelectionOptions();
        loadTransactions();
    }

    @FXML
    private void handleBorrowAction() {
        borrowMessageLabel.setText("");
        String teacherId = teacherIdComboBox.getValue();
        String toolId = extractToolId(toolIdComboBox.getValue());
        String quantityText = quantityField.getText().trim();

        if (teacherId == null || toolId == null || quantityText.isEmpty()) {
            borrowMessageLabel.setText("Select a teacher, tool, and quantity.");
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityText);
            if (quantity <= 0) {
                borrowMessageLabel.setText("Quantity must be greater than zero.");
                return;
            }
        } catch (NumberFormatException exception) {
            borrowMessageLabel.setText("Quantity must be a valid number.");
            return;
        }

        Tool tool = toolDAO.findByToolId(toolId);
        if (tool == null) {
            borrowMessageLabel.setText("Selected tool not found.");
            showErrorAlert("Tool Not Found", "The selected tool was not found in the inventory.");
            return;
        }

        if (tool.getQuantity() < quantity) {
            borrowMessageLabel.setText("Borrow quantity exceeds available stock.");
            showErrorAlert("Insufficient Quantity", "Borrow quantity exceeds available stock.");
            return;
        }

        // Prevent duplicate active borrow for same teacher & tool
        if (transactionDAO.hasActiveBorrow(teacherId, toolId)) {
            borrowMessageLabel.setText("Teacher already has this tool borrowed.");
            showErrorAlert("Duplicate Borrow", "This teacher already has an active borrow for the selected tool.");
            return;
        }

        String transactionId = generateTransactionId();
        TransactionRecord record = new TransactionRecord(0, transactionId, teacherId, toolId, quantity, LocalDate.now().toString(), null, "BORROWED");
        boolean transactionAdded = transactionDAO.addTransaction(record);
        boolean quantityUpdated = toolDAO.updateQuantity(toolId, tool.getQuantity() - quantity);

        if (transactionAdded && quantityUpdated) {
            loadTransactions();
            loadSelectionOptions();
            quantityField.clear();
            DashboardController.refreshMetrics();
            borrowMessageLabel.setText("Borrow transaction completed.");
            showSuccessAlert("Success", "Borrow transaction completed successfully.");
        } else {
            borrowMessageLabel.setText("Unable to complete borrowing.");
            showErrorAlert("Error", "Unable to complete borrowing. Please try again.");
        }
    }

    @FXML
    private void handleClearForm() {
        teacherIdComboBox.getSelectionModel().clearSelection();
        toolIdComboBox.getSelectionModel().clearSelection();
        quantityField.clear();
        transactionTable.getSelectionModel().clearSelection();
        borrowMessageLabel.setText("");
        borrowMessageLabel.getStyleClass().removeAll("error", "success");
    }

    @FXML
    private void handleBackToDashboard() {
        loadScreen("/fxml/Dashboard.fxml", "Dashboard");
    }


    private void loadSelectionOptions() {
        List<Teacher> teachers = teacherDAO.getAllTeachers();
        teacherIdComboBox.setItems(FXCollections.observableArrayList(teachers.stream().map(Teacher::getTeacherId).toList()));

        List<Tool> tools = toolDAO.getAllTools();
        toolIdComboBox.setItems(FXCollections.observableArrayList(
                tools.stream()
                        .filter(tool -> tool.getQuantity() > 0)
                        .map(tool -> tool.getToolId() + " - " + tool.getToolName() + " (" + tool.getQuantity() + " available)")
                        .toList()
        ));
    }

    private String extractToolId(String toolOption) {
        if (toolOption == null || toolOption.isBlank()) {
            return null;
        }
        int separatorIndex = toolOption.indexOf(" - ");
        return separatorIndex >= 0 ? toolOption.substring(0, separatorIndex) : toolOption;
    }

    private String generateTransactionId() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "TR-" + datePart + "-";
        int nextNumber = transactionDAO.countTransactionsByPrefix(prefix) + 1;
        return prefix + String.format("%03d", nextNumber);
    }

    private void loadTransactions() {
        List<TransactionRecord> transactions = transactionDAO.getAllTransactions();
        transactionTable.setItems(FXCollections.observableArrayList(transactions));
    }

    private void loadScreen(String resource, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) transactionTable.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle(title);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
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
}
