package com.exam.dao;

import com.exam.model.Admin;
import com.exam.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Admin} persistence operations.
 */
public class AdminDAO {

    private static final String SQL_FIND_BY_USERNAME =
            "SELECT id, username, password, created_at FROM admins WHERE username = ?";

    private static final String SQL_EXISTS_ANY_ADMIN =
            "SELECT 1 FROM admins LIMIT 1";

    private static final String SQL_COUNT_ADMINS_FOR_UPDATE =
            "SELECT COUNT(*) FROM admins FOR UPDATE";

    private static final String SQL_INSERT_ADMIN =
            "INSERT INTO admins (username, password) VALUES (?, ?)";

    /**
     * Functional interface supplying JDBC connections (allows testing without static DB lookup).
     */
    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection getConnection() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public AdminDAO() {
        this(DBConnection::getConnection);
    }

    public AdminDAO(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier, "connectionSupplier must not be null");
    }

    /**
     * Finds an administrator by exact username.
     *
     * @param username administrator username
     * @return {@link Optional} containing the matching {@link Admin}, or empty if not found
     * @throws SQLException if a database error occurs
     */
    public Optional<Admin> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Admin admin = new Admin(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getTimestamp("created_at"));
                    return Optional.of(admin);
                }
                return Optional.empty();
            }
        }
    }

    /**
     * Checks whether at least one administrator account exists in the database.
     *
     * @return {@code true} if an admin row exists; {@code false} otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean existsAnyAdmin() throws SQLException {
        try (Connection conn = connectionSupplier.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXISTS_ANY_ADMIN);
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    /**
     * Atomically inserts the first administrator account only if no admin currently exists.
     *
     * @param username     initial admin username
     * @param passwordHash BCrypt-hashed password
     * @return generated primary key ID of the newly created admin
     * @throws IllegalStateException if an admin account already exists
     * @throws SQLException          if a database error occurs
     */
    public int createInitialAdmin(String username, String passwordHash) throws SQLException {
        if (username == null || username.isBlank() || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Username and password hash must not be blank.");
        }

        try (Connection conn = connectionSupplier.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement countStmt = conn.prepareStatement(SQL_COUNT_ADMINS_FOR_UPDATE);
                     ResultSet rs = countStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException(
                                "Initial admin setup refused: an administrator account already exists.");
                    }
                }

                int generatedId;
                try (PreparedStatement insertStmt = conn.prepareStatement(SQL_INSERT_ADMIN, Statement.RETURN_GENERATED_KEYS)) {
                    insertStmt.setString(1, username.trim());
                    insertStmt.setString(2, passwordHash);
                    insertStmt.executeUpdate();
                    try (ResultSet keys = insertStmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getInt(1);
                        } else {
                            throw new SQLException("Creating initial admin failed; no generated ID returned.");
                        }
                    }
                }

                conn.commit();
                return generatedId;
            } catch (SQLException | RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                    // Preserve original outcome if connection is already closed/broken.
                }
            }
        }
    }
}
