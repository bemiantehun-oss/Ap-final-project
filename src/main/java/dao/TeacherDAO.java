package dao;

import database.DBConnection;
import model.Teacher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO (Data Access Object) for Teacher entity operations.
 *
 * This class handles all database operations related to teachers:
 * - Add new teachers to the system
 * - Update existing teacher information
 * - Delete teachers from the system
 * - Search and retrieve teacher records
 *
 * All database queries use PreparedStatements to prevent SQL injection attacks.
 */
public class TeacherDAO {

    // SQL queries as constants for reusability and maintainability
    private static final String INSERT_TEACHER_SQL = "INSERT INTO teachers(teacher_id, full_name, department, phone, is_deleted) VALUES(?,?,?,?,?)";
    private static final String UPDATE_TEACHER_SQL = "UPDATE teachers SET full_name = ?, department = ?, phone = ? WHERE teacher_id = ? AND is_deleted = 0";
    private static final String DELETE_TEACHER_SQL = "UPDATE teachers SET is_deleted = 1 WHERE teacher_id = ?";
    private static final String SELECT_ALL_TEACHERS_SQL = "SELECT id, teacher_id, full_name, department, phone, is_deleted FROM teachers WHERE is_deleted = 0";
    private static final String SEARCH_TEACHER_SQL = "SELECT id, teacher_id, full_name, department, phone, is_deleted FROM teachers WHERE is_deleted = 0 AND (teacher_id LIKE ? OR full_name LIKE ?)";
    private static final String SELECT_BY_TEACHER_ID_SQL = "SELECT id, teacher_id, full_name, department, phone, is_deleted FROM teachers WHERE teacher_id = ? AND is_deleted = 0";
    private static final String SELECT_ACTIVE_TEACHER_IDS_SQL = "SELECT teacher_id FROM teachers WHERE is_deleted = 0";

    /**
     * Adds a new teacher to the database.
     *
     * @param teacher The Teacher object containing teacher details
     * @return true if insertion was successful, false otherwise
     */
    public boolean addTeacher(Teacher teacher) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_TEACHER_SQL)) {
            statement.setString(1, teacher.getTeacherId());
            statement.setString(2, teacher.getFullName());
            statement.setString(3, teacher.getDepartment());
            statement.setString(4, teacher.getPhoneNumber());
            statement.setInt(5, 0); // is_deleted = 0 (active)
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Updates an existing teacher's information in the database.
     *
     * @param teacher The Teacher object with updated details
     * @return true if update was successful, false otherwise
     */
    public boolean updateTeacher(Teacher teacher) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_TEACHER_SQL)) {
            statement.setString(1, teacher.getFullName());
            statement.setString(2, teacher.getDepartment());
            statement.setString(3, teacher.getPhoneNumber());
            statement.setString(4, teacher.getTeacherId());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Deletes a teacher from the database by teacher ID.
     *
     * @param teacherId The unique identifier of the teacher to delete
     * @return true if deletion was successful, false otherwise
     */
    public boolean deleteTeacher(String teacherId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_TEACHER_SQL)) {
            statement.setString(1, teacherId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            exception.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all teachers from the database.
     *
     * @return List of all Teacher objects, empty list if no teachers exist
     */
    public List<Teacher> getAllTeachers() {
        List<Teacher> teachers = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_TEACHERS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                teachers.add(mapRow(resultSet));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return teachers;
    }

    /**
     * Searches for teachers matching a query string.
     * Searches in both teacher ID and full name fields.
     *
     * @param query The search query string
     * @return List of matching Teacher objects
     */
    public List<Teacher> searchTeachers(String query) {
        List<Teacher> teachers = new ArrayList<>();
        String parameter = "%" + query + "%";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SEARCH_TEACHER_SQL)) {
            statement.setString(1, parameter);
            statement.setString(2, parameter);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    teachers.add(mapRow(resultSet));
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return teachers;
    }

    /**
     * Finds a specific teacher by their unique teacher ID.
     *
     * @param teacherId The unique teacher identifier
     * @return Teacher object if found, null otherwise
     */
    public Teacher findByTeacherId(String teacherId) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_TEACHER_ID_SQL)) {
            statement.setString(1, teacherId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return null;
    }

    /**
     * Gets all ACTIVE (non-deleted) teacher IDs from the database.
     * This is used for generating new teacher IDs and finding gaps for reuse.
     * Deleted teacher IDs are NOT included, so they can be reused.
     *
     * @return List of all ACTIVE teacher IDs in the database
     */
    public List<String> getActiveTeacherIds() {
        List<String> teacherIds = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ACTIVE_TEACHER_IDS_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                teacherIds.add(resultSet.getString("teacher_id"));
            }
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
        return teacherIds;
    }

    /**
     * Maps a database ResultSet row to a Teacher object.
     * This helper method extracts column values and creates a Teacher instance.
     *
     * @param resultSet The SQL ResultSet to extract data from
     * @return A Teacher object populated with data from the ResultSet
     * @throws SQLException if an error occurs reading the ResultSet
     */
    private Teacher mapRow(ResultSet resultSet) throws SQLException {
        Teacher teacher = new Teacher();
        teacher.setId(resultSet.getInt("id"));
        teacher.setTeacherId(resultSet.getString("teacher_id"));
        teacher.setFullName(resultSet.getString("full_name"));
        teacher.setDepartment(resultSet.getString("department"));
        teacher.setPhoneNumber(resultSet.getString("phone"));
        teacher.setIsDeleted(resultSet.getInt("is_deleted"));
        return teacher;
    }
}
