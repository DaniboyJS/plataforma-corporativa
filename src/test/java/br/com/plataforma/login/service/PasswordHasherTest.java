package br.com.plataforma.login.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import br.com.plataforma.login.service.PasswordHasher;

public class PasswordHasherTest {

    @Test
    void shouldGenerateHashDifferentFromOriginalPassword() {

        String password = "SenhaTeste123";

        String hash = PasswordHasher.hashPassword(password);

        assertNotEquals(password, hash);
    }

    @Test
    void shouldAcceptCorrectPassword() {

        String password = "SenhaTeste123";

        String hash = PasswordHasher.hashPassword(password);

        assertTrue(PasswordHasher.verify(password, hash));
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String password = "SenhaTeste123";

        String hash = PasswordHasher.hashPassword(password);

        assertFalse(
                PasswordHasher.verify("SenhaErrada123", hash)
        );
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {

        String password = "SenhaTeste123";

        String hash1 = PasswordHasher.hashPassword(password);
        String hash2 = PasswordHasher.hashPassword(password);

        assertNotEquals(hash1, hash2);
    }
}
