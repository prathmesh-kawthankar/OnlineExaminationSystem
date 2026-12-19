package com.exam.dao;

import com.exam.model.Admin;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminDAOTest {

    @Test
    void findByUsernameReturnsMappedAdminUsingPreparedStatement() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true);
        when(rs.getInt("id")).thenReturn(7);
        when(rs.getString("username")).thenReturn("testadmin");
        when(rs.getString("password")).thenReturn("$2a$12$fakehashvalue");
        when(rs.getTimestamp("created_at")).thenReturn(Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));

        AdminDAO dao = new AdminDAO(() -> conn);
        Optional<Admin> result = dao.findByUsername(" testadmin ");

        assertTrue(result.isPresent());
        assertEquals(7, result.get().getId());
        assertEquals("testadmin", result.get().getUsername());
        verify(ps).setString(1, "testadmin");
    }

    @Test
    void findByUsernameReturnsEmptyForBlankInputWithoutQuerying() throws SQLException {
        Connection conn = mock(Connection.class);
        AdminDAO dao = new AdminDAO(() -> conn);

        assertTrue(dao.findByUsername("   ").isEmpty());
        assertTrue(dao.findByUsername(null).isEmpty());
    }

    @Test
    void createInitialAdminRefusesWhenAdminAlreadyExists() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement countStmt = mock(PreparedStatement.class);
        ResultSet countRs = mock(ResultSet.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(eq("SELECT COUNT(*) FROM admins FOR UPDATE"))).thenReturn(countStmt);
        when(countStmt.executeQuery()).thenReturn(countRs);
        when(countRs.next()).thenReturn(true);
        when(countRs.getInt(1)).thenReturn(1);

        AdminDAO dao = new AdminDAO(() -> conn);

        assertThrows(IllegalStateException.class, () -> dao.createInitialAdmin("testadmin", "$2a$12$hash"));
        verify(conn).rollback();
    }

    @Test
    void createInitialAdminInsertsAndCommitsWhenNoAdminExists() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement countStmt = mock(PreparedStatement.class);
        ResultSet countRs = mock(ResultSet.class);
        PreparedStatement insertStmt = mock(PreparedStatement.class);
        ResultSet keysRs = mock(ResultSet.class);

        when(conn.getAutoCommit()).thenReturn(true);
        when(conn.prepareStatement(eq("SELECT COUNT(*) FROM admins FOR UPDATE"))).thenReturn(countStmt);
        when(countStmt.executeQuery()).thenReturn(countRs);
        when(countRs.next()).thenReturn(true);
        when(countRs.getInt(1)).thenReturn(0);

        when(conn.prepareStatement(eq("INSERT INTO admins (username, password) VALUES (?, ?)"),
                eq(Statement.RETURN_GENERATED_KEYS))).thenReturn(insertStmt);
        when(insertStmt.getGeneratedKeys()).thenReturn(keysRs);
        when(keysRs.next()).thenReturn(true);
        when(keysRs.getInt(1)).thenReturn(1);

        AdminDAO dao = new AdminDAO(() -> conn);
        int id = dao.createInitialAdmin("testadmin", "$2a$12$hash");

        assertEquals(1, id);
        verify(insertStmt).setString(1, "testadmin");
        verify(insertStmt).setString(2, "$2a$12$hash");
        verify(conn).commit();
    }

    @Test
    void existsAnyAdminReflectsQueryResult() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false);

        AdminDAO dao = new AdminDAO(() -> conn);
        assertFalse(dao.existsAnyAdmin());
    }
}
