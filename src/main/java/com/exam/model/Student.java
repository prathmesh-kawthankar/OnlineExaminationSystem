package com.exam.model;

import java.sql.Timestamp;

/**
 * Domain model representing a registered student in the {@code students} table.
 */
public class Student {

    private int id;
    private String fullName;
    private String email;
    private String username;
    private String passwordHash;
    private Timestamp createdAt;

    public Student() {
    }

    public Student(int id, String fullName, String email, String username, String passwordHash, Timestamp createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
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

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
        return "Student{id=" + id
                + ", fullName='" + fullName + '\''
                + ", email='" + email + '\''
                + ", username='" + username + '\''
                + ", createdAt=" + createdAt + '}';
    }
}
