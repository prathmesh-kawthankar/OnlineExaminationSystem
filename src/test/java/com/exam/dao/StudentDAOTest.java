package com.exam.dao;

import com.exam.model.Student;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentDAOTest {

    @Test
    void findByUsernameOrEmailMapsStudentViaPreparedStatement() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getInt("id")).thenReturn(12);
        when(rs.getString("full_name")).thenReturn("Test Student");
        when(rs.getString("email")).thenReturn("student@example.com");
        when(rs.getString("username")).thenReturn("student01");
        when(rs.getString("password")).thenReturn("$2a$12$samplehash");
        when(rs.getTimestamp("created_at")).thenReturn(Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));

        StudentDAO dao = new StudentDAO(() -> conn);
        Optional<Student> result = dao.findByUsernameOrEmail(" Student@Example.com ");

        assertTrue(result.isPresent());
        assertEquals(12, result.get().getId());
        assertEquals("Test Student", result.get().getFullName());
        assertEquals("student@example.com", result.get().getEmail());
        assertEquals("student01", result.get().getUsername());
        verify(ps).setString(1, "Student@Example.com");
        verify(ps).setString(2, "student@example.com");
    }

    @Test
    void existsByEmailAndUsernameUseNormalizedPreparedStatements() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true).thenReturn(false);

        StudentDAO dao = new StudentDAO(() -> conn);

        assertTrue(dao.existsByEmail(" User@Example.com "));
        verify(ps).setString(1, "user@example.com");

        assertFalse(dao.existsByUsername(" student01 "));
        verify(ps).setString(1, "student01");
    }

    @Test
    void createStudentInsertsNormalizedDataAndReturnsGeneratedId() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet keys = mock(ResultSet.class);

        when(conn.prepareStatement(anyString(), eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(ps);
        when(ps.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getInt(1)).thenReturn(42);

        StudentDAO dao = new StudentDAO(() -> conn);
        int id = dao.createStudent(" Test Student ", " Student@Example.com ", " student01 ", "$2a$12$samplehash");

        assertEquals(42, id);
        verify(ps).setString(1, "Test Student");
        verify(ps).setString(2, "student@example.com");
        verify(ps).setString(3, "student01");
        verify(ps).setString(4, "$2a$12$samplehash");
    }
}
