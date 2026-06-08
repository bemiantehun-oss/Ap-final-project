package controller;

import dao.TeacherDAO;
import dao.TransactionDAO;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import utility.ValidationUtil;
import utility.AppLogger;
import java.util.logging.Logger;
import model.Teacher;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class TeacherManagementController {

    @FXML
    private TextField teacherIdField;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField departmentField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField searchField;

    @FXML
    private Button searchButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Label teacherMessageLabel;

    @FXML
    private TableView<Teacher> teacherTable;

    @FXML
    private TableColumn<Teacher, String> teacherIdColumn;

    @FXML
    private TableColumn<Teacher, String> fullNameColumn;

    @FXML
    private TableColumn<Teacher, String> departmentColumn;

    @FXML
    private TableColumn<Teacher, String> phoneColumn;

    private final TeacherDAO teacherDAO = new TeacherDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private static final Logger logger = AppLogger.getLogger(TeacherManagementController.class.getName());

    @FXML
    public void initialize() {
        teacherIdColumn.setCellValueFactory(new PropertyValueFactory<>("teacherId"));
        fullNameColumn.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("department"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phoneNumber"));
        teacherIdField.setEditable(false);
        teacherIdField.setPromptText("Auto-generated");

        phoneField.setTextFormatter(new TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.length() > 13) {
                return null;
            }
            if (newText.isEmpty()) {
                return change;
            }
            if (!newText.matches("\\+?\\d*")) {
                return null;
            }
            if (!newText.matches("\\+?|\\+2|\\+25|\\+251\\d*")) {
                return null;
            }
            return change;
        }));

        fullNameField.setTextFormatter(new TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.matches("[A-Za-z\\s]*")) {
                return change;
            }
            return null;
        }));

        departmentField.setTextFormatter(new TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.matches("[A-Za-z]*")) {
                return change;
            }
            return null;
        }));

        // Toggle validation styles as the user types
        phoneField.textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.isEmpty()) {
                phoneField.getStyleClass().removeAll("error", "valid");
                return;
            }
            if (ValidationUtil.isValidPhoneNumber(newText)) {
                phoneField.getStyleClass().remove("error");
                if (!phoneField.getStyleClass().contains("valid")) phoneField.getStyleClass().add("valid");
            } else {
                phoneField.getStyleClass().remove("valid");
                if (!phoneField.getStyleClass().contains("error")) phoneField.getStyleClass().add("error");
            }
        });

        teacherTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                populateForm(newSelection);
            }
        });

        loadTeachers();
        System.out.println("✓ TeacherManagementController initialized");
    }

    @FXML
    private void handleAddTeacher() {
        teacherMessageLabel.setText("");
        String teacherId = generateTeacherId();
        String fullName = fullNameField.getText().trim();
        String department = departmentField.getText().trim();
        String phone = phoneField.getText().trim();

        if (fullName.isEmpty() || department.isEmpty() || phone.isEmpty()) {
            setStatusMessage("Please complete all teacher fields.", false);
            showErrorAlert("Validation Error", "Please fill in Full Name, Department, and Phone.");
            return;
        }

        if (!fullName.matches("[A-Za-z\\s]{3,100}")) {
            setStatusMessage("Full Name contains invalid characters.", false);
            showErrorAlert("Validation Error", "Full Name may only include letters and spaces.");
            return;
        }

        if (!department.matches("[A-Za-z]{2,50}")) {
            setStatusMessage("Department contains invalid characters.", false);
            showErrorAlert("Validation Error", "Department may only include letters.");
            return;
        }

        if (!ValidationUtil.isValidPhoneNumber(phone)) {
            setStatusMessage("Phone number must start with +251 and contain 9 digits.", false);
            showErrorAlert("Validation Error", "Phone number must start with +251 and contain 9 digits.");
            return;
        }

        boolean success = teacherDAO.addTeacher(new Teacher(0, teacherId, fullName, department, phone));
        if (success) {
            loadTeachers();
            clearForm();
            setStatusMessage("Teacher added successfully.", true);
                    showSuccessAlert("Success", "Teacher '" + fullName + "' added successfully.");
            logger.info(() -> "Added teacher: " + teacherId + " (" + fullName + ")");
        } else {
            setStatusMessage("Unable to add teacher.", false);
                    showErrorAlert("Error", "Unable to add teacher to database. Please try again.");
        }
    }

    @FXML
    private void handleUpdateTeacher() {
        teacherMessageLabel.setText("");
        Teacher selected = teacherTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            teacherMessageLabel.setText("Select a teacher to update.");
                        showErrorAlert("No Selection", "Please select a teacher from the table to update.");
            return;
        }

        String fullName = fullNameField.getText().trim();
        String department = departmentField.getText().trim();
        String phone = phoneField.getText().trim();

        if (fullName.isEmpty() || department.isEmpty() || phone.isEmpty()) {
            showErrorAlert("Validation Error", "Please fill in all fields: Full Name, Department, and Phone.");
            setStatusMessage("Please complete all teacher fields.", false);
            return;
        }

        if (!fullName.matches("[A-Za-z\\s]{3,100}")) {
            setStatusMessage("Full Name contains invalid characters.", false);
            showErrorAlert("Validation Error", "Full Name may only include letters and spaces.");
            return;
        }

        if (!department.matches("[A-Za-z]{2,50}")) {
            setStatusMessage("Department contains invalid characters.", false);
            showErrorAlert("Validation Error", "Department may only include letters.");
            return;
        }

        if (!ValidationUtil.isValidPhoneNumber(phone)) {
            setStatusMessage("Phone number must start with +251 and contain 9 digits.", false);
            showErrorAlert("Validation Error", "Phone number must start with +251 and contain 9 digits.");
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Update");
        confirmAlert.setHeaderText("Update Teacher");
        confirmAlert.setContentText("Are you sure you want to update teacher '" + selected.getTeacherId() + "'?");
        Optional<ButtonType> result = confirmAlert.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        selected.setFullName(fullName);
        selected.setDepartment(department);
        selected.setPhoneNumber(phone);

        boolean success = teacherDAO.updateTeacher(selected);
        if (success) {
            loadTeachers();
            setStatusMessage("Teacher updated successfully.", true);
                    showSuccessAlert("Success", "Teacher updated successfully.");
            logger.info(() -> "Updated teacher: " + selected.getTeacherId());
        } else {
            setStatusMessage("Unable to update teacher.", false);
                    showErrorAlert("Error", "Unable to update teacher. Please try again.");
        }
    }

    @FXML
    private void handleDeleteTeacher() {
        teacherMessageLabel.setText("");
        Teacher selected = teacherTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            teacherMessageLabel.setText("Select a teacher to delete.");
            showErrorAlert("No Selection", "Please select a teacher to delete.");
            return;
        }

        // Check if teacher has active borrowed items
        int activeBorrows = transactionDAO.countActiveBorrowsByTeacher(selected.getTeacherId());
        if (activeBorrows > 0) {
            String message = "Cannot delete teacher - " + activeBorrows + " item(s) still borrowed.";
            setStatusMessage(message, false);
            showErrorAlert("Cannot Delete", message + "\n\nPlease ensure all borrowed items are returned before deleting this teacher.");
            return;
        }

        // Show confirmation dialog
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Teacher");
        confirmAlert.setContentText("Are you sure you want to delete teacher '" + selected.getFullName() + "'?");

        Optional<ButtonType> result = confirmAlert.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        boolean success = teacherDAO.deleteTeacher(selected.getTeacherId());
        if (success) {
            loadTeachers();
            clearForm();
            setStatusMessage("Teacher deleted successfully.", true);
                    showSuccessAlert("Success", "Teacher deleted successfully.");
            logger.info(() -> "Deleted teacher: " + selected.getTeacherId());
        } else {
            setStatusMessage("Unable to delete teacher.", false);
                    showErrorAlert("Error", "Unable to delete teacher. Please try again.");
        }
    }

    @FXML
    private void handleSearchTeacher() {
        teacherMessageLabel.setText("");
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            loadTeachers();
            return;
        }
        List<Teacher> teachers = teacherDAO.searchTeachers(query);
        teacherTable.setItems(FXCollections.observableArrayList(teachers));
    }

    @FXML
    private void handleClearForm() {
        teacherTable.getSelectionModel().clearSelection();
        clearForm();
    }

    @FXML
    private void handleBackToDashboard() {
        loadScreen("/fxml/Dashboard.fxml", "Dashboard");
    }

    // Phone validation moved to utility.ValidationUtil
    @FXML
    private void loadTeachers() {
        List<Teacher> teachers = teacherDAO.getAllTeachers();
        teacherTable.setItems(FXCollections.observableArrayList(teachers));
    }

    private void populateForm(Teacher teacher) {
        teacherIdField.setText(teacher.getTeacherId());
        fullNameField.setText(teacher.getFullName());
        departmentField.setText(teacher.getDepartment());
        phoneField.setText(teacher.getPhoneNumber());
    }

    private void clearForm() {
        teacherIdField.clear();
        fullNameField.clear();
        departmentField.clear();
        phoneField.clear();
        clearStatusMessage();
    }

    private String generateTeacherId() {
        List<String> activeTeacherIds = teacherDAO.getActiveTeacherIds();
        System.out.println("DEBUG: Active teacher IDs from database: " + activeTeacherIds);
        
        // Collect all existing numeric IDs from ACTIVE teachers only
        java.util.Set<Integer> activeIds = new java.util.HashSet<>();
        int maxId = 0;
        
        for (String teacherId : activeTeacherIds) {
            if (teacherId != null && teacherId.matches("T-\\d+")) {
                int number = Integer.parseInt(teacherId.substring(2));
                activeIds.add(number);
                maxId = Math.max(maxId, number);
                System.out.println("DEBUG: Found active ID " + teacherId + " -> numeric: " + number);
            }
        }
        
        System.out.println("DEBUG: Active numeric IDs: " + activeIds);
        System.out.println("DEBUG: Max ID: " + maxId);
        
        // Find the first gap in the sequence (reuse deleted teacher IDs)
        for (int i = 1; i <= maxId; i++) {
            if (!activeIds.contains(i)) {
                String gapId = "T-" + String.format("%03d", i);
                System.out.println("DEBUG: Found gap at position " + i + " (deleted ID) -> reusing: " + gapId);
                return gapId;
            }
        }
        
        // If no gaps found, use the next sequential ID
        String nextId = "T-" + String.format("%03d", maxId + 1);
        System.out.println("DEBUG: No gaps found, creating next sequential ID: " + nextId);
        return nextId;
    }

    private void setStatusMessage(String message, boolean success) {
        teacherMessageLabel.setText(message);
        teacherMessageLabel.getStyleClass().removeAll("error", "success");
        if (success) {
            teacherMessageLabel.getStyleClass().add("success");
        } else {
            teacherMessageLabel.getStyleClass().add("error");
        }
    }

    private void clearStatusMessage() {
        teacherMessageLabel.setText("");
        teacherMessageLabel.getStyleClass().removeAll("error", "success");
    }

    /**
     * Show a success alert dialog to the user
     */
    private void showSuccessAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Show an error alert dialog to the user
     */
    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void loadScreen(String resource, String title) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(resource));
            Stage stage = (Stage) teacherTable.getScene().getWindow();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle(title);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }
}
