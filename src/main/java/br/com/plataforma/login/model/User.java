
package br.com.plataforma.login.model;

import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.Role;

public class User {

    private int id;
    private Employee employee;
    private String passwordHash;
    private Role role;

    public User(
            int id,
            Employee employee,
            String passwordHash,
            Role role
    ) {
        this.id = id;
        this.employee = employee;
        this.passwordHash = passwordHash;
        this.role = role;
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

    public Role getRole() {
        return role;
    }
}
