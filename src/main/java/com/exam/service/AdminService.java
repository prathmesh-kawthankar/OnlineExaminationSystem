package com.exam.service;

import com.exam.dao.AdminDAO;
import com.exam.model.Admin;
import com.exam.util.PasswordUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Business logic layer for administrator authentication and one-time initial admin creation.
 */
public class AdminService {

    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final Pattern VALID_USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");

    private final AdminDAO adminDAO;

    public AdminService() {
        this(new AdminDAO());
    }

    public AdminService(AdminDAO adminDAO) {
        this.adminDAO = Objects.requireNonNull(adminDAO, "adminDAO must not be null");
    }

    /**
     * Authentication outcome returned by {@link #authenticate(String, String)}.
     */
    public enum AuthStatus {
        SUCCESS,
        VALIDATION_ERROR,
        INVALID_CREDENTIALS,
        DATABASE_ERROR
    }

    /**
     * Structured authentication result keeping business outcomes separate from Servlets.
     */
    public record AuthResult(AuthStatus status, Admin admin, String message) {
        public boolean isSuccess() {
            return status == AuthStatus.SUCCESS && admin != null;
        }
    }

    /**
     * Validates input and verifies administrator credentials using BCrypt.
     *
     * @param username      supplied username
     * @param plainPassword supplied plain-text password
     * @return {@link AuthResult} indicating success, validation failure, bad credentials, or database error
     */
    public AuthResult authenticate(String username, String plainPassword) {
        String trimmedUsername = username == null ? "" : username.trim();

        if (trimmedUsername.isEmpty() || plainPassword == null || plainPassword.isEmpty()) {
            return new AuthResult(
                    AuthStatus.VALIDATION_ERROR,
                    null,
                    "Username and password are required.");
        }

        if (trimmedUsername.length() > MAX_USERNAME_LENGTH) {
            return new AuthResult(
                    AuthStatus.VALIDATION_ERROR,
                    null,
                    "Username must not exceed " + MAX_USERNAME_LENGTH + " characters.");
        }

        try {
            Optional<Admin> adminOpt = adminDAO.findByUsername(trimmedUsername);
            if (adminOpt.isEmpty()) {
                return new AuthResult(
                        AuthStatus.INVALID_CREDENTIALS,
                        null,
                        "Invalid username or password.");
            }

            Admin admin = adminOpt.get();
            if (!PasswordUtil.verifyPassword(plainPassword, admin.getPasswordHash())) {
                return new AuthResult(
                        AuthStatus.INVALID_CREDENTIALS,
                        null,
                        "Invalid username or password.");
            }

            return new AuthResult(AuthStatus.SUCCESS, admin, null);
        } catch (SQLException ex) {
            System.err.println("[AdminService] Database error during admin authentication: " + ex.getMessage());
            return new AuthResult(
                    AuthStatus.DATABASE_ERROR,
                    null,
                    "Unable to verify credentials due to a database error. Please try again later.");
        }
    }

    /**
     * Checks whether any administrator account already exists.
     *
     * @return {@code true} if at least one admin exists
     * @throws SQLException if a database error occurs
     */
    public boolean hasExistingAdmin() throws SQLException {
        return adminDAO.existsAnyAdmin();
    }

    /**
     * Creates the first administrator account using a BCrypt-hashed password.
     * Refuses to proceed if any administrator account already exists.
     *
     * @param username      initial admin username
     * @param plainPassword initial admin plain-text password
     * @return newly created admin ID
     * @throws IllegalArgumentException if username or password does not meet validation rules
     * @throws IllegalStateException    if an administrator already exists
     * @throws SQLException             if a database error occurs
     */
    public int initializeFirstAdmin(String username, String plainPassword) throws SQLException {
        String trimmedUsername = username == null ? "" : username.trim();
        if (trimmedUsername.length() < MIN_USERNAME_LENGTH || trimmedUsername.length() > MAX_USERNAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Username must be between " + MIN_USERNAME_LENGTH + " and " + MAX_USERNAME_LENGTH + " characters.");
        }
        if (!VALID_USERNAME_PATTERN.matcher(trimmedUsername).matches()) {
            throw new IllegalArgumentException(
                    "Username may only contain letters, numbers, dots, underscores, and hyphens.");
        }
        if (plainPassword == null || plainPassword.length() < MIN_PASSWORD_LENGTH || plainPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters and not blank.");
        }

        if (adminDAO.existsAnyAdmin()) {
            throw new IllegalStateException(
                    "Initial admin setup refused: an administrator account already exists.");
        }

        String passwordHash = PasswordUtil.hashPassword(plainPassword);
        return adminDAO.createInitialAdmin(trimmedUsername, passwordHash);
    }
}
