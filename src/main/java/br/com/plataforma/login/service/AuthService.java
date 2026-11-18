package br.com.plataforma.login.service;

import java.util.Locale;
import java.util.Optional;

import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;

public class AuthService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    public AuthService(UserRepository userRepository) {
        this(userRepository, new EmployeeRepository());
    }

    public AuthService(
            UserRepository userRepository,
            EmployeeRepository employeeRepository
    ) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
    }

    private String normalizeAndValidateEmail(String email) {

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

    public User authenticate(String email, String password) {

        if (email == null || email.isBlank()) {
            return null;
        }

        if (password == null || password.isBlank()) {
            return null;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail);

        if (user == null) {
            return null;
        }

        boolean passwordMatches = PasswordHasher.verify(
                password,
                user.getPasswordHash()
        );

        if (!passwordMatches) {
            return null;
        }

        return user;
    }

    public void firstAccess(
            String email,
            String password,
            String passwordConfirmation
    ) {

        String normalizedEmail =
                normalizeAndValidateEmail(email);

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "A senha deve possuir pelo menos 8 caracteres."
            );
        }

        if (!password.equals(passwordConfirmation)) {
            throw new IllegalArgumentException(
                    "As senhas não coincidem."
            );
        }

        Optional<Employee> employeeOptional =
                employeeRepository.findByEmail(normalizedEmail);

        Employee employee = employeeOptional.orElseThrow(
                () -> new IllegalArgumentException(
                        "Nenhum funcionário foi encontrado com esse e-mail."
                )
        );

        if (userRepository.accountExists(employee.getId())) {
            throw new IllegalArgumentException(
                    "Este funcionário já possui uma conta de acesso."
            );
        }

        String passwordHash =
                PasswordHasher.hashPassword(password);

        userRepository.createAccount(
                employee.getId(),
                Role.FUNCIONARIO,
                passwordHash
        );
    }
}
