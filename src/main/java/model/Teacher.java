package model;

/**
 * Model class representing a Teacher in the Teaching Tools Management System.
 *
 * A Teacher is a staff member who:
 * - Has a unique teacher ID for identification
 * - Can borrow tools from the inventory
 * - Has contact information (phone number)
 * - Is associated with a specific department
 *
 * Teachers are managed by administrators through the Teacher Management module.
 */
public class Teacher {

    private int id;                 // Unique database identifier (auto-generated)
    private String teacherId;       // Unique teacher ID (e.g., "T001") - must be unique
    private String fullName;        // Full name of the teacher
    private String department;      // Department the teacher belongs to (e.g., "Science", "Math")
    private String phoneNumber;     // Contact phone number
    private int isDeleted;          // Soft delete flag (0 = active, 1 = deleted)

    /**
     * No-argument constructor for creating an empty Teacher object.
     */
    public Teacher() {
    }

    /**
     * Constructor to create a Teacher with all required fields.
     *
     * @param id the database identifier
     * @param teacherId the unique teacher ID
     * @param fullName the teacher's full name
     * @param department the teacher's department
     * @param phoneNumber the teacher's phone number
     */
    public Teacher(int id, String teacherId, String fullName, String department, String phoneNumber) {
        this(id, teacherId, fullName, department, phoneNumber, 0);
    }

    /**
     * Constructor to create a Teacher with all fields including isDeleted flag.
     *
     * @param id the database identifier
     * @param teacherId the unique teacher ID
     * @param fullName the teacher's full name
     * @param department the teacher's department
     * @param phoneNumber the teacher's phone number
     * @param isDeleted the soft delete flag (0 = active, 1 = deleted)
     */
    public Teacher(int id, String teacherId, String fullName, String department, String phoneNumber, int isDeleted) {
        this.id = id;
        this.teacherId = teacherId;
        this.fullName = fullName;
        this.department = department;
        this.phoneNumber = phoneNumber;
        this.isDeleted = isDeleted;
    }

    /**
     * Gets the database identifier for this teacher.
     *
     * @return the unique database ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the database identifier for this teacher.
     *
     * @param id the unique database ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets the unique teacher ID (e.g., "T001").
     *
     * @return the teacher ID
     */
    public String getTeacherId() {
        return teacherId;
    }

    /**
     * Sets the unique teacher ID.
     * Must be unique across all teachers in the system.
     *
     * @param teacherId the teacher ID to set
     */
    public void setTeacherId(String teacherId) {
        this.teacherId = teacherId;
    }

    /**
     * Gets the teacher's full name.
     *
     * @return the full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Sets the teacher's full name.
     *
     * @param fullName the full name to set
     */
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    /**
     * Gets the teacher's department.
     *
     * @return the department name
     */
    public String getDepartment() {
        return department;
    }

    /**
     * Sets the teacher's department.
     *
     * @param department the department to set
     */
    public void setDepartment(String department) {
        this.department = department;
    }

    /**
     * Gets the teacher's phone number.
     *
     * @return the phone number
     */
    public String getPhoneNumber() {
        return phoneNumber;
    }

    /**
     * Sets the teacher's phone number.
     *
     * @param phoneNumber the phone number to set
     */
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    /**
     * Gets the soft delete flag for this teacher.
     *
     * @return 0 if active, 1 if deleted
     */
    public int getIsDeleted() {
        return isDeleted;
    }

    /**
     * Sets the soft delete flag for this teacher.
     *
     * @param isDeleted 0 for active, 1 for deleted
     */
    public void setIsDeleted(int isDeleted) {
        this.isDeleted = isDeleted;
    }
}
