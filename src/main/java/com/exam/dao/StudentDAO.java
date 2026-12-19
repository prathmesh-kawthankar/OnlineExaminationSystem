package com.exam.dao;

import com.exam.model.Student;
import com.exam.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Student} persistence operations.
 */
public class StudentDAO {

    private static final String SQL_FIND_BY_USERNAME =
            "SELECT id, full_name, email, username, password, created_at FROM students WHERE username = ?";

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT id, full_name, email, username, password, created_at FROM students WHERE email = ?";

    private static final String SQL_FIND_BY_USERNAME_OR_EMAIL =
            "SELECT id, full_name, email, username, password, created_at FROM students WHERE username = ? OR email = ?";

    private static final String SQL_EXISTS_BY_EMAIL =
            "SELECT 1 FROM students WHERE email = ? LIMIT 1";

    private static final String SQL_EXISTS_BY_USERNAME =
            "SELECT 1 FROM students WHERE username = ? LIMIT 1";

    private static final String SQL_INSERT_STUDENT =
            "INSERT INTO students (full_name, email, username, password) VALUES (?, ?, ?, ?)";

    /**
     * Functional interface supplying JDBC connections (allows testing without static DB lookup).
     */
    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public StudentDAO() {
        this(DBConnection::getConnection);
    }

    public StudentDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
    }

    public Optional<Student> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return findSingle(SQL_FIND_BY_USERNAME, username.trim());
    }

    public Optional<Student> findByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return findSingle(SQL_FIND_BY_EMAIL, email.trim().toLowerCase(Locale.ROOT));
    }

    public Optional<Student> findByUsernameOrEmail(String identifier) throws SQLException {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String trimmed = identifier.trim();
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USERNAME_OR_EMAIL)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapStudent(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        return existsBySingleParam(SQL_EXISTS_BY_EMAIL, email.trim().toLowerCase(Locale.ROOT));
    }

    public boolean existsByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        return existsBySingleParam(SQL_EXISTS_BY_USERNAME, username.trim());
    }

    public int createStudent(String fullName, String email, String username, String passwordHash) throws SQLException {
        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || username == null || username.isBlank()
                || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Student registration fields must not be blank.");
        }

        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT_STUDENT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, email.trim().toLowerCase(Locale.ROOT));
            ps.setString(3, username.trim());
            ps.setString(4, passwordHash);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("Creating student failed; no generated ID returned.");
            }
        }
    }

    private Optional<Student> findSingle(String sql, String param) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapStudent(rs)) : Optional.empty();
            }
        }
    }

    private boolean existsBySingleParam(String sql, String param) throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Student mapStudent(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getTimestamp("created_at"));
    }
}
