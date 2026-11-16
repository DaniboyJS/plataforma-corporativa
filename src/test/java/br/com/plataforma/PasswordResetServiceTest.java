package br.com.plataforma;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.EmploymentStatus;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.PasswordHasher;
import br.com.plataforma.login.service.PasswordResetService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PasswordResetServiceTest {

    @TempDir
    Path tempDir;

    private String previousDbPath;

    private UserRepository userRepository;
    private PasswordResetService passwordResetService;

    private final String email = "teste@empresa.com";
    private final String oldPassword = "SenhaAntiga123";

    @BeforeEach
    void setUp() {

        previousDbPath = System.getProperty("plataforma.db.path");

        System.setProperty(
                "plataforma.db.path",
                tempDir.resolve("test.db").toString()
        );

        Database.initialize();

        userRepository = new UserRepository();

        userRepository.createAccount(
                "Usuário Teste",
                email,
                Role.FUNCIONARIO,
                EmploymentStatus.ATIVO,
                PasswordHasher.hashPassword(oldPassword)
        );

        passwordResetService = new PasswordResetService(userRepository);
    }

    @AfterEach
    void tearDown() {

        if (previousDbPath == null) {
            System.clearProperty("plataforma.db.path");
        } else {
            System.setProperty(
                    "plataforma.db.path",
                    previousDbPath
            );
        }
    }

    @Test
    void shouldGenerateSixDigitCode() {

        String code = passwordResetService.requestCode(email);

        assertNotNull(code);
        assertTrue(code.matches("\\d{6}"));
    }

    @Test
    void shouldRejectUnknownEmail() {

        String code = passwordResetService.requestCode(
                "inexistente@empresa.com"
        );

        assertNull(code);
    }

    @Test
    void shouldAcceptCorrectCode() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldRejectIncorrectCode() {

        String code = passwordResetService.requestCode(email);

        String wrongCode = code.equals("000000")
                ? "000001"
                : "000000";

        assertFalse(
                passwordResetService.verifyCode(email, wrongCode)
        );

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldBlockAfterFiveIncorrectAttempts() {

        String code = passwordResetService.requestCode(email);

        String wrongCode = code.equals("000000")
                ? "000001"
                : "000000";

        for (int i = 0; i < 5; i++) {
            assertFalse(
                    passwordResetService.verifyCode(email, wrongCode)
            );
        }

        assertFalse(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldNotResetPasswordWithoutVerifiedCode() {

        String result = passwordResetService.requestCode(email);

        assertNotNull(result);

        assertFalse(
                passwordResetService.resetPassword(
                        email,
                        "NovaSenha123",
                        "NovaSenha123"
                )
        );
    }

    @Test
    void shouldRejectDifferentPasswords() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );

        assertFalse(
                passwordResetService.resetPassword(
                        email,
                        "NovaSenha123",
                        "SenhaDiferente123"
                )
        );
    }

    @Test
    void shouldResetPasswordSuccessfully() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );

        boolean result = passwordResetService.resetPassword(
                email,
                "NovaSenha123",
                "NovaSenha123"
        );

        assertTrue(result);

        User updatedUser = userRepository.findByEmail(email);

        assertNotNull(updatedUser);

        assertTrue(
                PasswordHasher.verify(
                        "NovaSenha123",
                        updatedUser.getPasswordHash()
                )
        );

        assertFalse(
                PasswordHasher.verify(
                        oldPassword,
                        updatedUser.getPasswordHash()
                )
        );
    }
}
