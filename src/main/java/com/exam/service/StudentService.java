package com.exam.service;

import com.exam.dao.StudentDAO;
import com.exam.model.Student;
import com.exam.util.PasswordUtil;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Business logic layer for student registration and authentication.
 */
public class StudentService {

    private static final int MIN_FULL_NAME_LENGTH = 2;
    private static final int MAX_FULL_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 150;
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 50;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 72;

    private static final Pattern VALID_EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern VALID_USERNAME_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._-]+$");

    private final StudentDAO studentDAO;

    public StudentService() {
        this(new StudentDAO());
    }

    public StudentService(StudentDAO studentDAO) {
        this.studentDAO = Objects.requireNonNull(studentDAO, "studentDAO must not be null");
    }

    public enum RegistrationStatus {
        SUCCESS,
        VALIDATION_ERROR,
        DUPLICATE_EMAIL,
        DUPLICATE_USERNAME,
        DATABASE_ERROR
    }

    public record RegistrationResult(RegistrationStatus status, Student student, String message) {
        public boolean isSuccess() {
            return status == RegistrationStatus.SUCCESS && student != null;
        }
    }

    public enum AuthStatus {
        SUCCESS,
        VALIDATION_ERROR,
        INVALID_CREDENTIALS,
        DATABASE_ERROR
    }

    public record AuthResult(AuthStatus status, Student student, String message) {
        public boolean isSuccess() {
            return status == AuthStatus.SUCCESS && student != null;
        }
    }

    /**
     * Validates student registration input, checks duplicate email/username,
     * hashes the password with BCrypt, and persists the new student.
     */
    public RegistrationResult register(String fullName,
                                       String email,
                                       String username,
                                       String password,
                                       String confirmPassword) {
        String trimmedName = fullName == null ? "" : fullName.trim();
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        String trimmedUsername = username == null ? "" : username.trim();

        String validationError = validateRegistrationInput(
                trimmedName, normalizedEmail, trimmedUsername, password, confirmPassword);
        if (validationError != null) {
            return new RegistrationResult(RegistrationStatus.VALIDATION_ERROR, null, validationError);
        }

        try {
            if (studentDAO.existsByEmail(normalizedEmail)) {
                return new RegistrationResult(
                        RegistrationStatus.DUPLICATE_EMAIL,
                        null,
                        "An account with this email address already exists.");
            }
            if (studentDAO.existsByUsername(trimmedUsername)) {
                return new RegistrationResult(
                        RegistrationStatus.DUPLICATE_USERNAME,
                        null,
                        "This username is already taken. Please choose another.");
            }

            String passwordHash = PasswordUtil.hashPassword(password);
            int studentId = studentDAO.createStudent(trimmedName, normalizedEmail, trimmedUsername, passwordHash);

            Student created = new Student(studentId, trimmedName, normalizedEmail, trimmedUsername, null, null);
            return new RegistrationResult(RegistrationStatus.SUCCESS, created, null);
        } catch (SQLIntegrityConstraintViolationException ex) {
            String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);
            if (msg.contains("uk_students_email") || msg.contains("email")) {
                return new RegistrationResult(
                        RegistrationStatus.DUPLICATE_EMAIL,
                        null,
                        "An account with this email address already exists.");
            }
            if (msg.contains("uk_students_username") || msg.contains("username")) {
                return new RegistrationResult(
                        RegistrationStatus.DUPLICATE_USERNAME,
                        null,
                        "This username is already taken. Please choose another.");
            }
            return new RegistrationResult(
                    RegistrationStatus.VALIDATION_ERROR,
                    null,
                    "Email or username is already registered.");
        } catch (SQLException ex) {
            System.err.println("[StudentService] Database error during student registration: " + ex.getMessage());
            return new RegistrationResult(
                    RegistrationStatus.DATABASE_ERROR,
                    null,
                    "Unable to complete registration due to a database error. Please try again later.");
        }
    }

    /**
     * Authenticates a student by username or email and BCrypt password verification.
     */
    public AuthResult authenticate(String identifier, String plainPassword) {
        String trimmedIdentifier = identifier == null ? "" : identifier.trim();

        if (trimmedIdentifier.isEmpty() || plainPassword == null || plainPassword.isEmpty()) {
            return new AuthResult(
                    AuthStatus.VALIDATION_ERROR,
                    null,
                    "Username/email and password are required.");
        }
        if (trimmedIdentifier.length() > MAX_EMAIL_LENGTH) {
            return new AuthResult(
                    AuthStatus.VALIDATION_ERROR,
                    null,
                    "Username or email must not exceed " + MAX_EMAIL_LENGTH + " characters.");
        }
        if (plainPassword.length() > MAX_PASSWORD_LENGTH) {
            return new AuthResult(
                    AuthStatus.INVALID_CREDENTIALS,
                    null,
                    "Invalid username/email or password.");
        }

        try {
            Optional<Student> studentOpt = studentDAO.findByUsernameOrEmail(trimmedIdentifier);
            if (studentOpt.isEmpty()) {
                return new AuthResult(
                        AuthStatus.INVALID_CREDENTIALS,
                        null,
                        "Invalid username/email or password.");
            }

            Student student = studentOpt.get();
            if (!PasswordUtil.verifyPassword(plainPassword, student.getPasswordHash())) {
                return new AuthResult(
                        AuthStatus.INVALID_CREDENTIALS,
                        null,
                        "Invalid username/email or password.");
            }

            return new AuthResult(AuthStatus.SUCCESS, student, null);
        } catch (SQLException ex) {
            System.err.println("[StudentService] Database error during student authentication: " + ex.getMessage());
            return new AuthResult(
                    AuthStatus.DATABASE_ERROR,
                    null,
                    "Unable to verify credentials due to a database error. Please try again later.");
        }
    }

    private static String validateRegistrationInput(String fullName,
                                                    String email,
                                                    String username,
                                                    String password,
                                                    String confirmPassword) {
        if (fullName.length() < MIN_FULL_NAME_LENGTH || fullName.length() > MAX_FULL_NAME_LENGTH) {
            return "Full name must be between " + MIN_FULL_NAME_LENGTH
                    + " and " + MAX_FULL_NAME_LENGTH + " characters.";
        }
        if (email.isEmpty() || email.length() > MAX_EMAIL_LENGTH || !VALID_EMAIL_PATTERN.matcher(email).matches()) {
            return "Please enter a valid email address (max " + MAX_EMAIL_LENGTH + " characters).";
        }
        if (username.length() < MIN_USERNAME_LENGTH || username.length() > MAX_USERNAME_LENGTH) {
            return "Username must be between " + MIN_USERNAME_LENGTH
                    + " and " + MAX_USERNAME_LENGTH + " characters.";
        }
        if (!VALID_USERNAME_PATTERN.matcher(username).matches()) {
            return "Username may only contain letters, numbers, dots, underscores, and hyphens.";
        }
        if (password == null || password.isBlank()
                || password.length() < MIN_PASSWORD_LENGTH
                || password.length() > MAX_PASSWORD_LENGTH) {
            return "Password must be between " + MIN_PASSWORD_LENGTH
                    + " and " + MAX_PASSWORD_LENGTH + " characters and not blank.";
        }
        if (!password.equals(confirmPassword)) {
            return "Password and confirm password do not match.";
        }
        return null;
    }
}
