package studentmanagement;

public class Teacher extends Person {
    private int teacherId;
    private int experience; // in years
    private String subject;

    public Teacher() {}

    public Teacher(int teacherId, int experience, String teacherName, String subject,
                   String teacherEmail, String contactNo, String gender) {
        super(teacherName, teacherEmail, contactNo, gender);
        this.teacherId = teacherId;
        this.experience = experience;
        this.subject = subject;
    }

    public int getTeacherId() { return teacherId; }
    public void setTeacherId(int teacherId) { this.teacherId = teacherId; }
    public int getExperience() { return experience; }
    public void setExperience(int experience) { this.experience = experience; }
    public String getTeacherName() { return name; }
    public void setTeacherName(String teacherName) { this.name = teacherName; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getTeacherEmail() { return email; }
    public void setTeacherEmail(String teacherEmail) { this.email = teacherEmail; }

    @Override
    public void displayRole() {
        System.out.println("Role: Teacher");
    }
}
