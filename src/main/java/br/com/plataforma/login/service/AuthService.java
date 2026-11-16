
package br.com.plataforma.login.service;

import java.util.Locale;

import br.com.plataforma.employee.model.EmploymentStatus;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;

public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    private String normalizeAndValidateEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "O e-mail é obrigatório."
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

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

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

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
            String name,
            String email,
            String password,
            String passwordConfirmation
    ) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome é obrigatório."
            );
        }

        String normalizedEmail = normalizeAndValidateEmail(email);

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

        if (userRepository.emailExists(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Este e-mail já está cadastrado."
            );
        }

        String passwordHash = PasswordHasher.hashPassword(password);

        userRepository.createAccount(
                name.trim(),
                normalizedEmail,
                Role.FUNCIONARIO,
                EmploymentStatus.ATIVO,
                passwordHash
        );
    }

    public void registerEmployee(
            String name,
            String email,
            Role role,
            String password
    ) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome do funcionário é obrigatório."
            );
        }

        String normalizedEmail = normalizeAndValidateEmail(email);

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "A senha deve possuir pelo menos 8 caracteres."
            );
        }

        if (role == null) {
            throw new IllegalArgumentException(
                    "O cargo do funcionário é obrigatório."
            );
        }

        if (userRepository.emailExists(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Este e-mail já está cadastrado."
            );
        }

        String passwordHash = PasswordHasher.hashPassword(password);

        userRepository.createAccount(
                name.trim(),
                normalizedEmail,
                role,
                EmploymentStatus.ATIVO,
                passwordHash
        );
    }
}
