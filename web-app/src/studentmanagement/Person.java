package studentmanagement;

// abstract class for common properties of student and teacher
public abstract class Person {
    protected String name;
    protected String email;
    protected String contactNo;
    protected String gender;

    public Person() {}

    public Person(String name, String email, String contactNo, String gender) {
        this.name = name;
        this.email = email;
        this.contactNo = contactNo;
        this.gender = gender;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContactNo() { return contactNo; }
    public void setContactNo(String contactNo) { this.contactNo = contactNo; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public abstract void displayRole();
}
