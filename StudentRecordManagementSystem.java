import java.io.*;
import java.util.*;
import java.util.concurrent.*;

// Interface for basic operations
interface StudentOperations {
    void addStudent(Student student);
    void updateStudent(String rollNo, Student updatedStudent);
    void deleteStudent(String rollNo);
    Student searchStudent(String rollNo);
    List<Student> getAllStudents();
}

// Abstract class for common student attributes
abstract class Person {
    protected String name;
    protected String rollNo;

    public Person(String name, String rollNo) {
        this.name = name;
        this.rollNo = rollNo;
    }

    public abstract void displayInfo();
}

// Student class
class Student extends Person implements Comparable<Student> {
    private int age;
    private double marks;
    private String grade;

    public Student(String name, String rollNo, int age, double marks) {
        super(name, rollNo);
        this.age = age;
        this.marks = marks;
        this.grade = calculateGrade(marks);
    }

    private String calculateGrade(double marks) {
        if (marks >= 90) return "A+";
        else if (marks >= 80) return "A";
        else if (marks >= 70) return "B";
        else if (marks >= 60) return "C";
        else if (marks >= 50) return "D";
        else return "F";
    }

    @Override
    public void displayInfo() {
        System.out.printf("Roll No: %s, Name: %s, Age: %d, Marks: %.2f, Grade: %s\n",
                rollNo, name, age, marks, grade);
    }

    @Override
    public int compareTo(Student other) {
        return Double.compare(other.marks, this.marks); // Descending order by marks
    }

    // Getters and Setters
    public String getName() { return name; }
    public String getRollNo() { return rollNo; }
    public int getAge() { return age; }
    public double getMarks() { return marks; }
    public String getGrade() { return grade; }

    public void setName(String name) { this.name = name; }
    public void setAge(int age) { this.age = age; }
    public void setMarks(double marks) {
        this.marks = marks;
        this.grade = calculateGrade(marks);
    }

    @Override
    public String toString() {
        return rollNo + "," + name + "," + age + "," + marks + "," + grade;
    }

    public static Student fromString(String data) {
        try {
            String[] parts = data.split(",");
            return new Student(parts[1], parts[0], Integer.parseInt(parts[2]),
                    Double.parseDouble(parts[3]));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid student data format");
        }
    }
}

// Custom Exception
class StudentManagementException extends Exception {
    public StudentManagementException(String message) {
        super(message);
    }
}

// File Handler class
class FileHandler {
    private static final String FILE_NAME = "students.txt";

    public static void saveStudents(List<Student> students) throws StudentManagementException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_NAME))) {
            for (Student student : students) {
                writer.println(student.toString());
            }
        } catch (IOException e) {
            throw new StudentManagementException("Error saving students to file: " + e.getMessage());
        }
    }

    public static List<Student> loadStudents() throws StudentManagementException {
        List<Student> students = new ArrayList<>();
        File file = new File(FILE_NAME);

        if (!file.exists()) {
            return students;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(FILE_NAME))) {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    students.add(Student.fromString(line));
                } catch (IllegalArgumentException e) {
                    System.out.println("Skipping invalid line: " + line);
                }
            }
        } catch (IOException e) {
            throw new StudentManagementException("Error loading students from file: " + e.getMessage());
        }
        return students;
    }
}

// Student Management System implementing the interface
class StudentManagementSystem implements StudentOperations {
    private List<Student> students;
    private Scanner scanner;

    public StudentManagementSystem() {
        this.students = Collections.synchronizedList(new ArrayList<>());
        this.scanner = new Scanner(System.in);
        loadDataWithThreading();
    }

    private void loadDataWithThreading() {
        System.out.println("Loading student data...");

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<List<Student>> future = executor.submit(() -> {
            Thread.sleep(2000); // Simulate loading delay
            return FileHandler.loadStudents();
        });

        try {
            this.students = Collections.synchronizedList(future.get());
            System.out.println("Data loaded successfully!");
        } catch (InterruptedException | ExecutionException e) {
            System.out.println("Error loading data: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    @Override
    public void addStudent(Student student) {
        try {
            if (searchStudent(student.getRollNo()) != null) {
                throw new StudentManagementException("Student with roll number " + student.getRollNo() + " already exists!");
            }
            students.add(student);
            FileHandler.saveStudents(students);
            System.out.println("Student added successfully!");
        } catch (StudentManagementException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void updateStudent(String rollNo, Student updatedStudent) {
        try {
            Student existingStudent = searchStudent(rollNo);
            if (existingStudent == null) {
                throw new StudentManagementException("Student with roll number " + rollNo + " not found!");
            }

            existingStudent.setName(updatedStudent.getName());
            existingStudent.setAge(updatedStudent.getAge());
            existingStudent.setMarks(updatedStudent.getMarks());

            FileHandler.saveStudents(students);
            System.out.println("Student updated successfully!");
        } catch (StudentManagementException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public void deleteStudent(String rollNo) {
        try {
            Student student = searchStudent(rollNo);
            if (student == null) {
                throw new StudentManagementException("Student with roll number " + rollNo + " not found!");
            }

            students.remove(student);
            FileHandler.saveStudents(students);
            System.out.println("Student deleted successfully!");
        } catch (StudentManagementException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    @Override
    public Student searchStudent(String rollNo) {
        for (Student student : students) {
            if (student.getRollNo().equals(rollNo)) {
                return student;
            }
        }
        return null;
    }

    @Override
    public List<Student> getAllStudents() {
        return new ArrayList<>(students);
    }

    public List<Student> getStudentsSortedByMarks() {
        List<Student> sortedStudents = new ArrayList<>(students);
        Collections.sort(sortedStudents);
        return sortedStudents;
    }

    public void displayAllStudents() {
        if (students.isEmpty()) {
            System.out.println("No students in the system.");
            return;
        }

        System.out.println("\n=== All Students ===");
        for (Student student : students) {
            student.displayInfo();
        }
    }

    public void displaySortedStudents() {
        List<Student> sortedStudents = getStudentsSortedByMarks();

        if (sortedStudents.isEmpty()) {
            System.out.println("No students in the system.");
            return;
        }

        System.out.println("\n=== Students Sorted by Marks (Highest to Lowest) ===");
        for (Student student : sortedStudents) {
            student.displayInfo();
        }
    }

    private Student getStudentInput() {
        System.out.print("Enter Roll No: ");
        String rollNo = scanner.nextLine();
        System.out.print("Enter Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Age: ");
        int age = Integer.parseInt(scanner.nextLine());
        System.out.print("Enter Marks: ");
        double marks = Double.parseDouble(scanner.nextLine());

        return new Student(name, rollNo, age, marks);
    }

    public void run() {
        while (true) {
            System.out.println("\n=== Student Record Management System ===");
            System.out.println("1. Add Student");
            System.out.println("2. Update Student");
            System.out.println("3. Delete Student");
            System.out.println("4. Search Student");
            System.out.println("5. View All Students");
            System.out.println("6. View Students Sorted by Marks");
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");

            try {
                int choice = Integer.parseInt(scanner.nextLine());

                switch (choice) {
                    case 1:
                        Student newStudent = getStudentInput();
                        addStudent(newStudent);
                        break;
                    case 2:
                        System.out.print("Enter Roll No of student to update: ");
                        String updateRollNo = scanner.nextLine();
                        Student updatedStudent = getStudentInput();
                        updateStudent(updateRollNo, updatedStudent);
                        break;
                    case 3:
                        System.out.print("Enter Roll No of student to delete: ");
                        String deleteRollNo = scanner.nextLine();
                        deleteStudent(deleteRollNo);
                        break;
                    case 4:
                        System.out.print("Enter Roll No to search: ");
                        String searchRollNo = scanner.nextLine();
                        Student foundStudent = searchStudent(searchRollNo);
                        if (foundStudent != null) {
                            System.out.println("\nStudent Found:");
                            foundStudent.displayInfo();
                        } else {
                            System.out.println("Student not found!");
                        }
                        break;
                    case 5:
                        displayAllStudents();
                        break;
                    case 6:
                        displaySortedStudents();
                        break;
                    case 7:
                        System.out.println("Thank you for using Student Management System!");
                        return;
                    default:
                        System.out.println("Invalid choice! Please try again.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number.");
            } catch (Exception e) {
                System.out.println("An error occurred: " + e.getMessage());
            }
        }
    }
}

// Main class
public class StudentRecordManagementSystem {
    public static void main(String[] args) {
        StudentManagementSystem system = new StudentManagementSystem();
        system.run();
    }
}