package com.exam.model;

import java.sql.Timestamp;

/**
 * Domain model representing an administrator account in the {@code admins} table.
 */
public class Admin {

    private int id;
    private String username;
    private String passwordHash;
    private Timestamp createdAt;

    public Admin() {
    }

    public Admin(int id, String username, String passwordHash, Timestamp createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Admin{id=" + id + ", username='" + username + "', createdAt=" + createdAt + "}";
    }
}
