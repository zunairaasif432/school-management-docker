package studentmanagement;

public class Attendance {
    // encapsulation: data is private and reached only through getters and setters
    private int studentId;   // refers to a student (foreign key)
    private String date;
    private String status;   // Present or Absent

    public Attendance() {}

    public Attendance(int studentId, String date, String status) {
        this.studentId = studentId;
        this.date = date;
        this.status = status;
    }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
