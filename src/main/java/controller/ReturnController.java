package controller;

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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import model.Tool;
import model.TransactionRecord;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.util.Optional;

public class ReturnController {

    @FXML
    private TableView<TransactionRecord> borrowedTransactionTable;

    @FXML
    private TableColumn<TransactionRecord, String> transactionIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> teacherIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> toolIdColumn;

    @FXML
    private TableColumn<TransactionRecord, Integer> quantityColumn;

    @FXML
    private TableColumn<TransactionRecord, String> borrowDateColumn;

    @FXML
    private Label returnMessageLabel;

    @FXML
    private ComboBox<Integer> returnQuantityComboBox;

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final ToolDAO toolDAO = new ToolDAO();

    @FXML
    public void initialize() {
        transactionIdColumn.setCellValueFactory(new PropertyValueFactory<>("transactionId"));
        teacherIdColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        toolIdColumn.setCellValueFactory(new PropertyValueFactory<>("toolId"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantityBorrowed"));
        borrowDateColumn.setCellValueFactory(new PropertyValueFactory<>("borrowDate"));

        loadBorrowedTransactions();

        borrowedTransactionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            returnQuantityComboBox.getItems().clear();
            returnQuantityComboBox.setValue(null);
            if (newSelection != null) {
                for (int quantity = 1; quantity <= newSelection.getQuantityBorrowed(); quantity++) {
                    returnQuantityComboBox.getItems().add(quantity);
                }
                returnQuantityComboBox.setValue(newSelection.getQuantityBorrowed());
            }
        });
    }

    @FXML
    private void handleReturnAction() {
        returnMessageLabel.setText("");
        TransactionRecord selected = borrowedTransactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            returnMessageLabel.setText("Select a borrowed transaction to return.");
            showErrorAlert("No Selection", "Please select a borrowed transaction to return.");
            return;
        }
        Integer returnQuantity = returnQuantityComboBox.getValue();
        if (returnQuantity == null || returnQuantity <= 0) {
            returnMessageLabel.setText("Select the quantity to return.");
            showErrorAlert("Validation Error", "Please select how many items to return.");
            return;
        }
        if (returnQuantity > selected.getQuantityBorrowed()) {
            returnMessageLabel.setText("Return quantity cannot exceed borrowed quantity.");
            showErrorAlert("Validation Error", "Return quantity cannot exceed the borrowed quantity.");
            return;
        }
        Tool tool = toolDAO.findByToolId(selected.getToolId());
        if (tool == null) {
            returnMessageLabel.setText("Tool record not found.");
            showErrorAlert("Tool Not Found", "Tool record for this transaction could not be located.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Return");
        confirm.setHeaderText("Return Tool");
        confirm.setContentText("Return " + returnQuantity + " item(s) from transaction '" + selected.getTransactionId() + "'?");
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isEmpty() || res.get() != ButtonType.OK) return;

        String returnDate = LocalDate.now().toString();
        boolean returned;
        if (returnQuantity == selected.getQuantityBorrowed()) {
            returned = transactionDAO.returnTransaction(selected.getTransactionId(), returnDate);
        } else {
            int remainingQuantity = selected.getQuantityBorrowed() - returnQuantity;
            returned = transactionDAO.updateBorrowedQuantity(selected.getTransactionId(), remainingQuantity)
                    && transactionDAO.addReturnHistory(new TransactionRecord(
                    0,
                    generateTransactionId(),
                    selected.getTeacherId(),
                    selected.getToolId(),
                    returnQuantity,
                    selected.getBorrowDate(),
                    returnDate,
                    "RETURNED"
            ));
        }
        boolean quantityUpdated = toolDAO.updateQuantity(tool.getToolId(), tool.getQuantity() + returnQuantity);

        if (returned && quantityUpdated) {
            loadBorrowedTransactions();
            returnQuantityComboBox.getItems().clear();
            returnQuantityComboBox.setValue(null);
            DashboardController.refreshMetrics();
            returnMessageLabel.setText("Tool return processed successfully.");
            showSuccessAlert("Success", "Returned " + returnQuantity + " item(s) and updated inventory.");
        } else {
            returnMessageLabel.setText("Unable to process return.");
            showErrorAlert("Error", "Unable to process return. Please try again.");
        }
    }

    @FXML
    private void handleBackToDashboard() {
        loadScreen("/fxml/Dashboard.fxml", "Dashboard");
    }

    private void loadBorrowedTransactions() {
        List<TransactionRecord> borrowedTransactions = transactionDAO.getBorrowedTransactions();
        borrowedTransactionTable.setItems(FXCollections.observableArrayList(borrowedTransactions));
    }

    private String generateTransactionId() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "TR-" + datePart + "-";
        int nextNumber = transactionDAO.countTransactionsByPrefix(prefix) + 1;
        return prefix + String.format("%03d", nextNumber);
    }

    private void loadScreen(String resource, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) borrowedTransactionTable.getScene().getWindow();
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
