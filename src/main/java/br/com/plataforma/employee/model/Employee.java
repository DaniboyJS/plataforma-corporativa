package br.com.plataforma.employee.model;

public class Employee {

    private int id;
    private String name;
    private String email;
    private Role role;
    private EmploymentStatus employmentStatus;

    public Employee(int id, String name, String email,
                    Role role, EmploymentStatus employmentStatus) {

        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.employmentStatus = employmentStatus;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public EmploymentStatus getEmploymentStatus() {
        return employmentStatus;
    }
}