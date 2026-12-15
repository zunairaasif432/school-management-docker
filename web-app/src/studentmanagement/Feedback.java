package studentmanagement;

public class Feedback {
    // encapsulation: data is private and reached only through getters and setters
    private int studentId;   // refers to a student (foreign key)
    private int teacherId;   // refers to a teacher (foreign key)
    private int rating;      // from 1 to 5
    private String message;  // the text the student wrote

    public Feedback() {}

    public Feedback(int studentId, int teacherId, int rating, String message) {
        this.studentId = studentId;
        this.teacherId = teacherId;
        this.rating = rating;
        this.message = message;
    }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public int getTeacherId() { return teacherId; }
    public void setTeacherId(int teacherId) { this.teacherId = teacherId; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
