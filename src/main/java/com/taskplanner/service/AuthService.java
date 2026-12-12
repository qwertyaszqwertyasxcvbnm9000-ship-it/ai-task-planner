package com.taskplanner.service;

import com.taskplanner.model.UserAccount;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.Optional;

@Service
public class AuthService {

    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final int PBKDF2_ITERATIONS = 65536;

    private final SecureRandom secureRandom = new SecureRandom();
    private final SqliteStorageService storageService;
    private final UserProfileService profileService;

    public AuthService(SqliteStorageService storageService, UserProfileService profileService) {
        this.storageService = storageService;
        this.profileService = profileService;
    }

    public AuthResult login(String identifier, String password) {
        if (identifier == null || identifier.isBlank()) {
            return AuthResult.error(AuthStatus.INVALID_INPUT, "Please enter your username or email.");
        }
        Optional<UserAccount> existing = storageService.findUserByIdentifier(identifier);
        if (existing.isEmpty()) {
            return AuthResult.userNotFound(identifier.trim());
        }

        UserAccount user = existing.get();
        if (password == null || !verifyPassword(password, user.getPasswordHash())) {
            return AuthResult.error(AuthStatus.INVALID_PASSWORD, "Incorrect password for this profile.");
        }

        String token = generateSessionToken();
        storageService.createSession(token, user.getUserId());
        profileService.ensureUserLoaded(user.getUserId());
        return AuthResult.success(token, UserView.from(user));
    }

    public AuthResult register(String username, String email, String fullName, String password) {
        String cleanUser = username != null ? username.trim() : "";
        String cleanEmail = email != null ? email.trim() : "";
        String cleanName = fullName != null ? fullName.trim() : "";

        if (cleanUser.length() < 2) {
            return AuthResult.error(AuthStatus.INVALID_INPUT, "Username must be at least 2 characters.");
        }
        if (cleanEmail.isEmpty()) {
            cleanEmail = cleanUser + "@pulsesched.local";
        }
        if (password == null || password.length() < 4) {
            return AuthResult.error(AuthStatus.INVALID_INPUT, "Password must be at least 4 characters.");
        }

        if (storageService.findUserByIdentifier(cleanUser).isPresent()
                || storageService.findUserByIdentifier(cleanEmail).isPresent()) {
            return AuthResult.error(AuthStatus.USER_EXISTS, "A profile with this username or email already exists.");
        }

        try {
            String hashed = hashPassword(password);
            UserAccount created = storageService.createUser(cleanUser, cleanEmail, cleanName, hashed);
            profileService.ensureUserLoaded(created.getUserId());
            String token = generateSessionToken();
            storageService.createSession(token, created.getUserId());
            return AuthResult.success(token, UserView.from(created));
        } catch (SQLException e) {
            return AuthResult.error(AuthStatus.USER_EXISTS, "Unable to create profile: " + e.getMessage());
        }
    }

    public Optional<UserView> getUserForToken(String token) {
        return storageService.findUserBySessionToken(token).map(UserView::from);
    }

    public void logout(String token) {
        storageService.deleteSession(token);
    }

    private String generateSessionToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashPassword(String password) {
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] hash = pbkdf2(password.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    private boolean verifyPassword(String password, String storedHash) {
        if (storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        try {
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            byte[] actual = pbkdf2(password.toCharArray(), salt);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, HASH_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("PBKDF2 hashing failed", e);
        }
    }

    public enum AuthStatus {
        SUCCESS, USER_NOT_FOUND, INVALID_PASSWORD, USER_EXISTS, INVALID_INPUT
    }

    public static class UserView {
        private final int userId;
        private final String username;
        private final String email;
        private final String fullName;

        public UserView(int userId, String username, String email, String fullName) {
            this.userId = userId;
            this.username = username;
            this.email = email;
            this.fullName = fullName;
        }

        public static UserView from(UserAccount account) {
            return new UserView(account.getUserId(), account.getUsername(), account.getEmail(), account.getFullName());
        }

        public int getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getFullName() { return fullName; }
    }

    public static class AuthResult {
        private final AuthStatus status;
        private final String message;
        private final String token;
        private final UserView user;
        private final String identifier;

        private AuthResult(AuthStatus status, String message, String token, UserView user, String identifier) {
            this.status = status;
            this.message = message;
            this.token = token;
            this.user = user;
            this.identifier = identifier;
        }

        public static AuthResult success(String token, UserView user) {
            return new AuthResult(AuthStatus.SUCCESS, "Signed in successfully.", token, user, null);
        }

        public static AuthResult userNotFound(String identifier) {
            return new AuthResult(
                    AuthStatus.USER_NOT_FOUND,
                    "No profile found for '" + identifier + "'. Would you like to create a new user?",
                    null,
                    null,
                    identifier
            );
        }

        public static AuthResult error(AuthStatus status, String message) {
            return new AuthResult(status, message, null, null, null);
        }

        public AuthStatus getStatus() { return status; }
        public String getMessage() { return message; }
        public String getToken() { return token; }
        public UserView getUser() { return user; }
        public String getIdentifier() { return identifier; }
    }
}
