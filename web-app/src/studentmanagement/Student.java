package studentmanagement;

public class Student extends Person {
    private int id;
    private String birthdate;
    private int age;
    private String fatherName;
    private String address;
    private double cgpa;

    public Student() {}

    public Student(int id, String birthdate, int age, String name, String fatherName, String email,
                   String address, String contactNo, String gender, double cgpa) {
        super(name, email, contactNo, gender);
        this.id = id;
        this.birthdate = birthdate;
        this.age = age;
        this.fatherName = fatherName;
        this.address = address;
        this.cgpa = cgpa;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getBirthDate() { return birthdate; }
    public void setBirthDate(String birthdate) { this.birthdate = birthdate; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getFatherName() { return fatherName; }
    public void setFatherName(String fatherName) { this.fatherName = fatherName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getCgpa() { return cgpa; }
    public void setCgpa(double cgpa) { this.cgpa = cgpa; }

    @Override
    public void displayRole() {
        System.out.println("Role: Student");
    }
}
