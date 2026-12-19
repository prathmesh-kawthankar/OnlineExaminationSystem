package com.exam.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing and verification utility backed by BCrypt.
 */
public final class PasswordUtil {

    private static final int BCRYPT_WORK_FACTOR = 12;

    private PasswordUtil() {
        // Utility class; prevent instantiation.
    }

    /**
     * Hashes a plain-text password using BCrypt with a random salt.
     *
     * @param plainPassword non-blank plain-text password
     * @return BCrypt password hash
     * @throws IllegalArgumentException if {@code plainPassword} is null or blank
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password must not be null or blank.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_WORK_FACTOR));
    }

    /**
     * Verifies a plain-text password against a stored BCrypt hash.
     *
     * @param plainPassword plain-text password supplied by user
     * @param storedHash    BCrypt hash retrieved from database
     * @return {@code true} if the password matches the stored hash; {@code false} otherwise
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.isEmpty()
                || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
