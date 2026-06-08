package controller;

import dao.TeacherDAO;
import dao.ToolDAO;
import dao.TransactionDAO;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.beans.property.SimpleStringProperty;
import model.Teacher;
import model.Tool;
import model.TransactionRecord;

import java.io.IOException;
import java.util.List;

public class SearchController {

    @FXML
    private TextField teacherSearchField;

    @FXML
    private TextField toolSearchField;

    @FXML
    private TextField transactionSearchField;

    @FXML
    private ComboBox<String> transactionStatusFilter;

    @FXML
    private DatePicker fromDatePicker;

    @FXML
    private DatePicker toDatePicker;

    @FXML
    private TableView<Teacher> teacherSearchTable;

    @FXML
    private TableColumn<Teacher, String> teacherIdColumn;

    @FXML
    private TableColumn<Teacher, String> fullNameColumn;

    @FXML
    private TableColumn<Teacher, String> departmentColumn;

    @FXML
    private TableColumn<Teacher, String> phoneColumn;

    @FXML
    private TableView<Tool> toolSearchTable;

    @FXML
    private TableColumn<Tool, String> searchToolIdColumn;

    @FXML
    private TableColumn<Tool, String> searchToolNameColumn;

    @FXML
    private TableColumn<Tool, String> searchCategoryColumn;

    @FXML
    private TableColumn<Tool, Integer> searchQuantityColumn;

    @FXML
    private TableColumn<Tool, String> searchStatusColumn;

    @FXML
    private TableView<TransactionRecord> transactionSearchTable;

    @FXML
    private TableColumn<TransactionRecord, String> transIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> transTeacherIdColumn;

    @FXML
    private TableColumn<TransactionRecord, String> transToolIdColumn;

    @FXML
    private TableColumn<TransactionRecord, Integer> transQuantityColumn;

    @FXML
    private TableColumn<TransactionRecord, String> transStatusColumn;

    @FXML
    private TableColumn<TransactionRecord, String> transReturnDateColumn;

    private final TeacherDAO teacherDAO = new TeacherDAO();
    private final ToolDAO toolDAO = new ToolDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();

    @FXML
    public void initialize() {
        teacherIdColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        fullNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("department"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phoneNumber"));

        searchToolIdColumn.setCellValueFactory(new PropertyValueFactory<>("toolId"));
        searchToolNameColumn.setCellValueFactory(new PropertyValueFactory<>("toolName"));
        searchCategoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        searchQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        searchStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getQuantity() > 0 ? "Available" : "Out of Stock"));

        transIdColumn.setCellValueFactory(new PropertyValueFactory<>("transactionId"));
        transTeacherIdColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        transToolIdColumn.setCellValueFactory(new PropertyValueFactory<>("toolId"));
        transQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantityBorrowed"));
        transStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        transReturnDateColumn.setCellValueFactory(new PropertyValueFactory<>("returnDate"));

        transactionStatusFilter.getItems().addAll("All", "BORROWED", "RETURNED");
        transactionStatusFilter.setValue("All");
        
        // Add listener to combo box to trigger search when selection changes
        transactionStatusFilter.valueProperty().addListener((obs, oldValue, newValue) -> {
            handleTransactionSearch();
        });

        loadAllSearchData();
    }

    @FXML
    private void handleTeacherSearch() {
        String query = teacherSearchField.getText().trim();
        List<Teacher> teachers = query.isEmpty() ? teacherDAO.getAllTeachers() : teacherDAO.searchTeachers(query);
        teacherSearchTable.setItems(FXCollections.observableArrayList(teachers));
    }

    @FXML
    private void handleToolSearch() {
        String query = toolSearchField.getText().trim();
        List<Tool> tools = query.isEmpty() ? toolDAO.getAllTools() : toolDAO.searchTools(query);
        toolSearchTable.setItems(FXCollections.observableArrayList(tools));
    }

    @FXML
    private void handleTransactionSearch() {
        String query = transactionSearchField.getText().trim();
        String status = transactionStatusFilter.getValue();
        if (status == null) {
            status = "All";
        }
        if (fromDatePicker.getValue() != null && toDatePicker.getValue() != null
                && fromDatePicker.getValue().isAfter(toDatePicker.getValue())) {
            showErrorAlert("Validation Error", "From date cannot be after To date.");
            return;
        }
        String fromDate = fromDatePicker.getValue() != null ? fromDatePicker.getValue().toString() : null;
        String toDate = toDatePicker.getValue() != null ? toDatePicker.getValue().toString() : null;
        List<TransactionRecord> transactions = transactionDAO.searchTransactions(query, status, fromDate, toDate);
        transactionSearchTable.setItems(FXCollections.observableArrayList(transactions));
    }

    @FXML
    private void handleTeacherReset() {
        teacherSearchField.clear();
        teacherSearchTable.setItems(FXCollections.observableArrayList(teacherDAO.getAllTeachers()));
    }

    @FXML
    private void handleToolReset() {
        toolSearchField.clear();
        toolSearchTable.setItems(FXCollections.observableArrayList(toolDAO.getAllTools()));
    }

    @FXML
    private void handleTransactionReset() {
        transactionSearchField.clear();
        transactionStatusFilter.setValue("All");
        fromDatePicker.setValue(null);
        toDatePicker.setValue(null);
        transactionSearchTable.setItems(FXCollections.observableArrayList(transactionDAO.getAllTransactions()));
    }

    @FXML
    private void handleBackToDashboard() {
        loadScreen("/fxml/Dashboard.fxml", "Dashboard");
    }

    private void loadAllSearchData() {
        teacherSearchTable.setItems(FXCollections.observableArrayList(teacherDAO.getAllTeachers()));
        toolSearchTable.setItems(FXCollections.observableArrayList(toolDAO.getAllTools()));
        transactionSearchTable.setItems(FXCollections.observableArrayList(transactionDAO.getAllTransactions()));
    }

    private void loadScreen(String resource, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) teacherSearchTable.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle(title);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
