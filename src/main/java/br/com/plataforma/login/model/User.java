package br.com.plataforma.login.model;

import br.com.plataforma.employee.model.Employee;

public class User {

    private int id;
    private Employee employee;
    private String passwordHash;

    public User(int id, Employee employee, String passwordHash) {
        this.id = id;
        this.employee = employee;
        this.passwordHash = passwordHash;
    }

    public int getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}