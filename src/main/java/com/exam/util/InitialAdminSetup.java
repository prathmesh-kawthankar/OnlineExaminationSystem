package com.exam.util;

import com.exam.service.AdminService;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Standalone one-time CLI utility to initialize the very first administrator account.
 *
 * <p>Refuses to execute if any administrator account already exists in the {@code admins} table.
 * Passwords are read locally, hashed with BCrypt, and never written to logs or source code.
 */
public final class InitialAdminSetup {

    private InitialAdminSetup() {
    }

    public static void main(String[] args) {
        AdminService adminService = new AdminService();
        try {
            if (adminService.hasExistingAdmin()) {
                System.err.println("Initialization refused: an administrator account already exists in the database.");
                System.exit(1);
                return;
            }

            Console console = System.console();
            String username;
            char[] passwordChars = null;
            char[] confirmChars = null;

            try {
                if (console != null) {
                    username = console.readLine("Enter initial admin username (3-50 chars): ");
                    passwordChars = console.readPassword("Enter initial admin password (min 8 chars): ");
                    confirmChars = console.readPassword("Confirm initial admin password: ");
                } else {
                    System.out.println("Warning: No interactive console detected; password input may be visible.");
                    BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                    System.out.print("Enter initial admin username (3-50 chars): ");
                    username = reader.readLine();
                    System.out.print("Enter initial admin password (min 8 chars): ");
                    String pwd = reader.readLine();
                    passwordChars = pwd != null ? pwd.toCharArray() : new char[0];
                    System.out.print("Confirm initial admin password: ");
                    String confirm = reader.readLine();
                    confirmChars = confirm != null ? confirm.toCharArray() : new char[0];
                }

                if (passwordChars == null || confirmChars == null || !Arrays.equals(passwordChars, confirmChars)) {
                    System.err.println("Error: Passwords do not match. No account was created.");
                    System.exit(1);
                    return;
                }

                String plainPassword = new String(passwordChars);
                int createdId = adminService.initializeFirstAdmin(username, plainPassword);
                System.out.println("Initial administrator created successfully (ID: " + createdId + ").");
            } finally {
                if (passwordChars != null) {
                    Arrays.fill(passwordChars, '\0');
                }
                if (confirmChars != null) {
                    Arrays.fill(confirmChars, '\0');
                }
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            System.err.println("Setup failed: " + ex.getMessage());
            System.exit(1);
        } catch (SQLException ex) {
            System.err.println("Database error during initial admin setup: " + ex.getMessage());
            System.exit(1);
        } catch (IOException ex) {
            System.err.println("Input error during initial admin setup: " + ex.getMessage());
            System.exit(1);
        }
    }
}
