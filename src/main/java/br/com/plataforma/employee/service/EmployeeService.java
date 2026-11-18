package br.com.plataforma.employee.service;

import java.util.List;
import java.util.Locale;

import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.repository.EmployeeRepository;

public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    private String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "O e-mail é obrigatório."
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        if (!normalizedEmail.matches(
                "^[\\p{L}0-9+_.-]+@[\\p{L}0-9.-]+\\.[\\p{L}]{2,}$"
        )) {
            throw new IllegalArgumentException(
                    "Informe um e-mail válido."
            );
        }

        return normalizedEmail;
    }

    public Employee findEmployeeById(int employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Funcionário não encontrado."
                ));
    }

    public Employee findEmployeeByEmail(String email) {
        String normalizedEmail = validateEmail(email);

        return employeeRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Funcionário não encontrado."
                ));
    }

    public List<Employee> findAllEmployees() {
        return employeeRepository.findAll();
    }
}
