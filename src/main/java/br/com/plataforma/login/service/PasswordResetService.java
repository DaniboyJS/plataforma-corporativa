
package br.com.plataforma.login.service;

import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PasswordResetService {

    private static final int CODE_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 5;
    private static final long EXPIRATION_MINUTES = 10;

    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, PendingReset> pendingResets = new HashMap<>();

    public PasswordResetService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String requestCode(String email) {

        if (email == null || email.isBlank()) {
            return null;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail);

        if (user == null) {
            return null;
        }

        String code = String.format(
                Locale.ROOT,
                "%0" + CODE_LENGTH + "d",
                secureRandom.nextInt(1_000_000)
        );

        String codeHash = PasswordHasher.hashPassword(code);

        Instant expiration = Instant.now().plusSeconds(
                EXPIRATION_MINUTES * 60
        );

        pendingResets.put(
                normalizedEmail,
                new PendingReset(codeHash, expiration)
        );

        return code;
    }

    public boolean verifyCode(String email, String code) {

        if (email == null || email.isBlank()
                || code == null
                || !code.matches("\\d{" + CODE_LENGTH + "}")) {
            return false;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        PendingReset pendingReset = pendingResets.get(normalizedEmail);

        if (pendingReset == null) {
            return false;
        }

        if (Instant.now().isAfter(pendingReset.expiration)) {
            pendingResets.remove(normalizedEmail);
            return false;
        }

        if (pendingReset.attempts >= MAX_ATTEMPTS) {
            pendingResets.remove(normalizedEmail);
            return false;
        }

        if (pendingReset.verified) {
            return true;
        }

        boolean valid = PasswordHasher.verify(
                code,
                pendingReset.codeHash
        );

        if (!valid) {
            pendingReset.attempts++;

            if (pendingReset.attempts >= MAX_ATTEMPTS) {
                pendingResets.remove(normalizedEmail);
            }

            return false;
        }

        pendingReset.verified = true;

        return true;
    }

    public boolean resetPassword(
            String email,
            String newPassword,
            String confirmation
    ) {

        if (email == null || email.isBlank()) {
            return false;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        PendingReset pendingReset = pendingResets.get(normalizedEmail);

        if (pendingReset == null) {
            return false;
        }

        if (Instant.now().isAfter(pendingReset.expiration)) {
            pendingResets.remove(normalizedEmail);
            return false;
        }

        if (!pendingReset.verified) {
            return false;
        }

        if (newPassword == null || newPassword.length() < 8) {
            return false;
        }

        if (!newPassword.equals(confirmation)) {
            return false;
        }

        String passwordHash = PasswordHasher.hashPassword(newPassword);

        boolean updated = userRepository.updatePasswordHash(
                normalizedEmail,
                passwordHash
        );

        if (updated) {
            pendingResets.remove(normalizedEmail);
        }

        return updated;
    }

    private static class PendingReset {

        private final String codeHash;
        private final Instant expiration;

        private int attempts;
        private boolean verified;

        private PendingReset(String codeHash, Instant expiration) {
            this.codeHash = codeHash;
            this.expiration = expiration;
            this.attempts = 0;
            this.verified = false;
        }
    }
}
