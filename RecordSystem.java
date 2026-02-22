import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

public class RecordSystem extends Application {

    // ==================== MODEL CLASSES ====================

    public enum StudentStatus {
        ACTIVE("Active"), INACTIVE("Inactive");
        private final String displayName;
        StudentStatus(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
        @Override public String toString() { return displayName; }
    }

    public static class Student implements Serializable {
        private static final long serialVersionUID = 1L;
        private String studentId;
        private String fullName;
        private String programme;
        private int level;
        private double gpa;
        private String email;
        private String phoneNumber;
        private LocalDate dateAdded;
        private StudentStatus status;

        public Student() {
            this.dateAdded = LocalDate.now();
            this.status = StudentStatus.ACTIVE;
        }

        public Student(String studentId, String fullName, String programme, int level,
                       double gpa, String email, String phoneNumber) {
            this();
            this.studentId = studentId;
            this.fullName = fullName;
            this.programme = programme;
            this.level = level;
            this.gpa = gpa;
            this.email = email;
            this.phoneNumber = phoneNumber;
        }

        // Getters and Setters
        public String getStudentId() { return studentId; }
        public void setStudentId(String studentId) { this.studentId = studentId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getProgramme() { return programme; }
        public void setProgramme(String programme) { this.programme = programme; }
        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = level; }
        public double getGpa() { return gpa; }
        public void setGpa(double gpa) { this.gpa = gpa; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
        public LocalDate getDateAdded() { return dateAdded; }
        public void setDateAdded(LocalDate dateAdded) { this.dateAdded = dateAdded; }
        public StudentStatus getStatus() { return status; }
        public void setStatus(StudentStatus status) { this.status = status; }
    }

    // ==================== SERVICE CLASS ====================

    public class ValidationService {
        private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9]{4,20}$");
        private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z\\s]{2,60}$");
        private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{10,15}$");
        private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@]+@[^@]+\\.[^@]+$");

        public List<String> validateStudent(Student student, boolean checkDuplicateId) {
            List<String> errors = new ArrayList<>();

            // Student ID validation
            if (student.getStudentId() == null || student.getStudentId().trim().isEmpty()) {
                errors.add("Student ID is required");
            } else if (!STUDENT_ID_PATTERN.matcher(student.getStudentId()).matches()) {
                errors.add("Student ID must be 4-20 characters (letters and digits only)");
            } else if (checkDuplicateId && findStudentById(student.getStudentId()) != null) {
                errors.add("Student ID must be unique");
            }

            // Full name validation
            if (student.getFullName() == null || student.getFullName().trim().isEmpty()) {
                errors.add("Full name is required");
            } else if (!NAME_PATTERN.matcher(student.getFullName()).matches()) {
                errors.add("Full name must be 2-60 characters and contain only letters and spaces");
            }

            // Programme validation
            if (student.getProgramme() == null || student.getProgramme().trim().isEmpty()) {
                errors.add("Programme is required");
            }

            // Level validation
            int level = student.getLevel();
            if (level < 100 || level > 400 || level % 100 != 0) {
                errors.add("Level must be one of: 100, 200, 300, 400");
            }

            // GPA validation
            double gpa = student.getGpa();
            if (gpa < 0.0 || gpa > 4.0) {
                errors.add("GPA must be between 0.0 and 4.0");
            }

            // Email validation
            if (student.getEmail() == null || student.getEmail().trim().isEmpty()) {
                errors.add("Email is required");
            } else if (!EMAIL_PATTERN.matcher(student.getEmail()).matches()) {
                errors.add("Email must contain @ and a dot (e.g., name@domain.com)");
            }

            // Phone validation
            if (student.getPhoneNumber() == null || student.getPhoneNumber().trim().isEmpty()) {
                errors.add("Phone number is required");
            } else {
                String phone = student.getPhoneNumber().replaceAll("[\\s\\-()]", "");
                if (!PHONE_PATTERN.matcher(phone).matches()) {
                    errors.add("Phone number must be 10-15 digits (digits only)");
                }
            }

            return errors;
        }
    }

    // ==================== DATA ACCESS ====================

    private static final String DATA_FILE = "students.dat";
    private ObservableList<Student> studentList;
    private FilteredList<Student> filteredList;
    private SortedList<Student> sortedList;
    private ValidationService validationService;

    // ==================== UI COMPONENTS ====================

    private TableView<Student> studentTable;
    private TextField searchField;
    private ComboBox<String> filterProgrammeCombo;
    private ComboBox<Integer> filterLevelCombo;
    private ComboBox<StudentStatus> filterStatusCombo;

    // ==================== INITIALIZATION ====================

    @Override
    public void start(Stage primaryStage) {
        initializeData();
        setupUI(primaryStage);
    }

    private void initializeData() {
        studentList = FXCollections.observableArrayList();
        loadStudents();
        filteredList = new FilteredList<>(studentList);
        sortedList = new SortedList<>(filteredList);
        validationService = new ValidationService();
    }

    @SuppressWarnings("unchecked")
    private void loadStudents() {
        File file = new File(DATA_FILE);
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                studentList.addAll((List<Student>) ois.readObject());
            } catch (IOException | ClassNotFoundException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to load students: " + e.getMessage());
            }
        }
    }

    private void saveStudents() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(new ArrayList<>(studentList));
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to save students: " + e.getMessage());
        }
    }

    // ==================== UI SETUP ====================

    private void setupUI(Stage primaryStage) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        // Top Section - Header
        root.setTop(createHeader());

        // Center Section - Table
        root.setCenter(createTableSection());

        // Bottom Section - Buttons
        root.setBottom(createButtonSection());

        Scene scene = new Scene(root, 1200, 700);
        primaryStage.setTitle("Student Management System");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    private VBox createHeader() {
        VBox header = new VBox(10);
        header.setPadding(new Insets(0, 0, 10, 0));

        Label title = new Label("Student Management System");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Separator separator = new Separator();

        // Search and Filter Section
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        searchField = new TextField();
        searchField.setPromptText("Search by ID or name");
        searchField.setPrefWidth(300);
        searchField.textProperty().addListener((obs, old, val) -> filterStudents());

        filterBar.getChildren().addAll(new Label("Search:"), searchField);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        filterBar.getChildren().add(spacer);

        filterBar.getChildren().add(new Label("Filter by:"));

        filterProgrammeCombo = new ComboBox<>();
        filterProgrammeCombo.getItems().addAll("Computer Science", "Information Technology",
                "Engineering", "Business", "Mathematics");
        filterProgrammeCombo.setPromptText("Programme");
        filterProgrammeCombo.setOnAction(e -> filterStudents());

        filterLevelCombo = new ComboBox<>();
        filterLevelCombo.getItems().addAll(100, 200, 300, 400);
        filterLevelCombo.setPromptText("Level");
        filterLevelCombo.setOnAction(e -> filterStudents());

        filterStatusCombo = new ComboBox<>();
        filterStatusCombo.getItems().addAll(StudentStatus.values());
        filterStatusCombo.setPromptText("Status");
        filterStatusCombo.setOnAction(e -> filterStudents());

        Button clearFiltersBtn = new Button("Clear Filters");
        clearFiltersBtn.setOnAction(e -> clearFilters());

        filterBar.getChildren().addAll(filterProgrammeCombo, filterLevelCombo,
                filterStatusCombo, clearFiltersBtn);

        // Sort Section
        HBox sortBar = new HBox(10);
        sortBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        sortBar.getChildren().add(new Label("Sort by:"));

        Button sortGpaAsc = new Button("GPA ↑");
        sortGpaAsc.setOnAction(e -> sortByGPA(true));

        Button sortGpaDesc = new Button("GPA ↓");
        sortGpaDesc.setOnAction(e -> sortByGPA(false));

        Button sortNameAsc = new Button("Name ↑");
        sortNameAsc.setOnAction(e -> sortByName(true));

        Button sortNameDesc = new Button("Name ↓");
        sortNameDesc.setOnAction(e -> sortByName(false));

        sortBar.getChildren().addAll(sortGpaAsc, sortGpaDesc, sortNameAsc, sortNameDesc);

        header.getChildren().addAll(title, separator, filterBar, sortBar);
        return header;
    }

    private VBox createTableSection() {
        VBox tableSection = new VBox(10);
        tableSection.setPadding(new Insets(10, 0, 10, 0));

        studentTable = new TableView<>();
        studentTable.setItems(sortedList);
        studentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Create columns
        TableColumn<Student, String> colId = new TableColumn<>("Student ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("studentId"));

        TableColumn<Student, String> colName = new TableColumn<>("Full Name");
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));

        TableColumn<Student, String> colProgramme = new TableColumn<>("Programme");
        colProgramme.setCellValueFactory(new PropertyValueFactory<>("programme"));

        TableColumn<Student, Integer> colLevel = new TableColumn<>("Level");
        colLevel.setCellValueFactory(new PropertyValueFactory<>("level"));

        TableColumn<Student, Double> colGpa = new TableColumn<>("GPA");
        colGpa.setCellValueFactory(new PropertyValueFactory<>("gpa"));

        TableColumn<Student, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        TableColumn<Student, String> colPhone = new TableColumn<>("Phone");
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phoneNumber"));

        TableColumn<Student, LocalDate> colDateAdded = new TableColumn<>("Date Added");
        colDateAdded.setCellValueFactory(new PropertyValueFactory<>("dateAdded"));
        colDateAdded.setCellFactory(col -> new TableCell<Student, LocalDate>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : formatter.format(date));
            }
        });

        TableColumn<Student, StudentStatus> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setCellFactory(col -> new TableCell<Student, StudentStatus>() {
            @Override
            protected void updateItem(StudentStatus status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status.getDisplayName());
                    setStyle(status == StudentStatus.ACTIVE ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
                }
            }
        });

        studentTable.getColumns().addAll(colId, colName, colProgramme, colLevel, colGpa,
                colEmail, colPhone, colDateAdded, colStatus);

        // Double-click to edit
        studentTable.setRowFactory(tv -> {
            TableRow<Student> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    showEditDialog(row.getItem());
                }
            });
            return row;
        });

        tableSection.getChildren().add(studentTable);
        VBox.setVgrow(studentTable, Priority.ALWAYS);

        return tableSection;
    }

    private HBox createButtonSection() {
        HBox buttonBar = new HBox(10);
        buttonBar.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(10, 0, 0, 0));

        Button addBtn = new Button("Add Student");
        addBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        addBtn.setOnAction(e -> handleAddStudent());

        Button updateBtn = new Button("Update Student");
        updateBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");
        updateBtn.setOnAction(e -> handleUpdateStudent());

        Button deleteBtn = new Button("Delete Student");
        deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        deleteBtn.setOnAction(e -> handleDeleteStudent());

        buttonBar.getChildren().addAll(addBtn, updateBtn, deleteBtn);
        return buttonBar;
    }

    // ==================== CRUD OPERATIONS ====================

    private void handleAddStudent() {
        Dialog<Student> dialog = createStudentDialog("Add New Student", null);
        Optional<Student> result = dialog.showAndWait();

        result.ifPresent(student -> {
            List<String> errors = validationService.validateStudent(student, true);
            if (errors.isEmpty()) {
                studentList.add(student);
                saveStudents();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Student added successfully.");
            } else {
                showAlert(Alert.AlertType.ERROR, "Validation Error", String.join("\n", errors));
            }
        });
    }

    private void handleUpdateStudent() {
        Student selected = studentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a student to update.");
            return;
        }
        showEditDialog(selected);
    }

    private void showEditDialog(Student student) {
        Student editCopy = new Student();
        copyStudentFields(student, editCopy);

        Dialog<Student> dialog = createStudentDialog("Update Student", student);
        Optional<Student> result = dialog.showAndWait();

        result.ifPresent(updatedStudent -> {
            List<String> errors = validationService.validateStudent(updatedStudent,
                    !student.getStudentId().equals(updatedStudent.getStudentId()));

            if (errors.isEmpty()) {
                int index = studentList.indexOf(student);
                if (index >= 0) {
                    studentList.set(index, updatedStudent);
                    saveStudents();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Student updated successfully.");
                }
            } else {
                showAlert(Alert.AlertType.ERROR, "Validation Error", String.join("\n", errors));
            }
        });
    }

    private void handleDeleteStudent() {
        Student selected = studentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a student to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Student");
        confirm.setContentText("Are you sure you want to delete " + selected.getFullName() + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            studentList.remove(selected);
            saveStudents();
            showAlert(Alert.AlertType.INFORMATION, "Success", "Student deleted successfully.");
        }
    }

    private Dialog<Student> createStudentDialog(String title, Student original) {
        Dialog<Student> dialog = new Dialog<>();
        dialog.setTitle(title);

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        // Create form fields
        TextField idField = new TextField();
        idField.setPromptText("Enter student ID");

        TextField nameField = new TextField();
        nameField.setPromptText("Enter full name");

        ComboBox<String> programmeCombo = new ComboBox<>();
        programmeCombo.getItems().addAll("Computer Science", "Information Technology",
                "Engineering", "Business", "Mathematics");
        programmeCombo.setPromptText("Select programme");

        ComboBox<Integer> levelCombo = new ComboBox<>();
        levelCombo.getItems().addAll(100, 200, 300, 400);
        levelCombo.setPromptText("Select level");

        TextField gpaField = new TextField();
        gpaField.setPromptText("Enter GPA (0.0-4.0)");

        TextField emailField = new TextField();
        emailField.setPromptText("Enter email");

        TextField phoneField = new TextField();
        phoneField.setPromptText("Enter phone number");

        ComboBox<StudentStatus> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll(StudentStatus.values());
        statusCombo.setValue(StudentStatus.ACTIVE);

        // If editing, populate fields
        if (original != null) {
            idField.setText(original.getStudentId());
            nameField.setText(original.getFullName());
            programmeCombo.setValue(original.getProgramme());
            levelCombo.setValue(original.getLevel());
            gpaField.setText(String.valueOf(original.getGpa()));
            emailField.setText(original.getEmail());
            phoneField.setText(original.getPhoneNumber());
            statusCombo.setValue(original.getStatus());
            idField.setDisable(true); // Can't change ID when editing
        }

        // Add fields to grid
        grid.add(new Label("Student ID:"), 0, 0);
        grid.add(idField, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Programme:"), 0, 2);
        grid.add(programmeCombo, 1, 2);
        grid.add(new Label("Level:"), 0, 3);
        grid.add(levelCombo, 1, 3);
        grid.add(new Label("GPA:"), 0, 4);
        grid.add(gpaField, 1, 4);
        grid.add(new Label("Email:"), 0, 5);
        grid.add(emailField, 1, 5);
        grid.add(new Label("Phone:"), 0, 6);
        grid.add(phoneField, 1, 6);
        grid.add(new Label("Status:"), 0, 7);
        grid.add(statusCombo, 1, 7);

        dialog.getDialogPane().setContent(grid);

        // Convert result
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                Student student = new Student();
                student.setStudentId(idField.getText().trim());
                student.setFullName(nameField.getText().trim());
                student.setProgramme(programmeCombo.getValue());
                student.setLevel(levelCombo.getValue() != null ? levelCombo.getValue() : 0);
                try {
                    student.setGpa(Double.parseDouble(gpaField.getText().trim()));
                } catch (NumberFormatException e) {
                    student.setGpa(0.0);
                }
                student.setEmail(emailField.getText().trim());
                student.setPhoneNumber(phoneField.getText().trim());
                student.setStatus(statusCombo.getValue());
                return student;
            }
            return null;
        });

        return dialog;
    }

    // ==================== UTILITY METHODS ====================

    private Student findStudentById(String studentId) {
        return studentList.stream()
                .filter(s -> s.getStudentId().equals(studentId))
                .findFirst()
                .orElse(null);
    }

    private void filterStudents() {
        String searchText = searchField.getText().toLowerCase();
        String programme = filterProgrammeCombo.getValue();
        Integer level = filterLevelCombo.getValue();
        StudentStatus status = filterStatusCombo.getValue();

        filteredList.setPredicate(student -> {
            // Search filter
            if (!searchText.isEmpty()) {
                if (!student.getStudentId().toLowerCase().contains(searchText) &&
                        !student.getFullName().toLowerCase().contains(searchText)) {
                    return false;
                }
            }

            // Programme filter
            if (programme != null && !programme.isEmpty()) {
                if (!student.getProgramme().equals(programme)) {
                    return false;
                }
            }

            // Level filter
            if (level != null) {
                if (student.getLevel() != level) {
                    return false;
                }
            }

            // Status filter
            if (status != null) {
                if (student.getStatus() != status) {
                    return false;
                }
            }

            return true;
        });
    }

    private void clearFilters() {
        searchField.clear();
        filterProgrammeCombo.setValue(null);
        filterLevelCombo.setValue(null);
        filterStatusCombo.setValue(null);
        filteredList.setPredicate(null);
    }

    private void sortByGPA(boolean ascending) {
        sortedList.setComparator((s1, s2) -> {
            if (ascending) {
                return Double.compare(s1.getGpa(), s2.getGpa());
            } else {
                return Double.compare(s2.getGpa(), s1.getGpa());
            }
        });
    }

    private void sortByName(boolean ascending) {
        sortedList.setComparator((s1, s2) -> {
            if (ascending) {
                return s1.getFullName().compareTo(s2.getFullName());
            } else {
                return s2.getFullName().compareTo(s1.getFullName());
            }
        });
    }

    private void copyStudentFields(Student source, Student target) {
        target.setStudentId(source.getStudentId());
        target.setFullName(source.getFullName());
        target.setProgramme(source.getProgramme());
        target.setLevel(source.getLevel());
        target.setGpa(source.getGpa());
        target.setEmail(source.getEmail());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setDateAdded(source.getDateAdded());
        target.setStatus(source.getStatus());
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ==================== MAIN METHOD ====================

    public static void main(String[] args) {
        launch(args);
    }
}