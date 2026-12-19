package com.exam.service;

import com.exam.dao.AdminDAO;
import com.exam.model.Admin;
import com.exam.service.AdminService.AuthResult;
import com.exam.service.AdminService.AuthStatus;
import com.exam.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    @Test
    void authenticateRejectsEmptyInputsWithoutDatabaseQuery() throws SQLException {
        AdminDAO dao = mock(AdminDAO.class);
        AdminService service = new AdminService(dao);

        AuthResult blankUser = service.authenticate("   ", "SamplePass#2026");
        AuthResult blankPass = service.authenticate("testadmin", "");

        assertEquals(AuthStatus.VALIDATION_ERROR, blankUser.status());
        assertEquals(AuthStatus.VALIDATION_ERROR, blankPass.status());
        assertFalse(blankUser.isSuccess());
        verify(dao, never()).findByUsername(anyString());
    }

    @Test
    void authenticateSucceedsWithValidBcryptCredentials() throws SQLException {
        AdminDAO dao = mock(AdminDAO.class);
        String samplePassword = "SamplePass#2026";
        Admin storedAdmin = new Admin(
                1,
                "testadmin",
                PasswordUtil.hashPassword(samplePassword),
                Timestamp.from(Instant.now()));

        when(dao.findByUsername("testadmin")).thenReturn(Optional.of(storedAdmin));

        AdminService service = new AdminService(dao);
        AuthResult result = service.authenticate(" testadmin ", samplePassword);

        assertTrue(result.isSuccess());
        assertEquals(AuthStatus.SUCCESS, result.status());
        assertNotNull(result.admin());
        assertEquals("testadmin", result.admin().getUsername());
    }

    @Test
    void authenticateRejectsInvalidPasswordAndUnknownUser() throws SQLException {
        AdminDAO dao = mock(AdminDAO.class);
        Admin storedAdmin = new Admin(
                1,
                "testadmin",
                PasswordUtil.hashPassword("SamplePass#2026"),
                Timestamp.from(Instant.now()));

        when(dao.findByUsername("testadmin")).thenReturn(Optional.of(storedAdmin));
        when(dao.findByUsername("unknown")).thenReturn(Optional.empty());

        AdminService service = new AdminService(dao);

        AuthResult wrongPass = service.authenticate("testadmin", "WrongPass#2026");
        AuthResult missingUser = service.authenticate("unknown", "SamplePass#2026");

        assertEquals(AuthStatus.INVALID_CREDENTIALS, wrongPass.status());
        assertEquals(AuthStatus.INVALID_CREDENTIALS, missingUser.status());
        assertNull(wrongPass.admin());
        assertNull(missingUser.admin());
    }

    @Test
    void authenticateHandlesDatabaseErrorGracefully() throws SQLException {
        AdminDAO dao = mock(AdminDAO.class);
        when(dao.findByUsername("testadmin")).thenThrow(new SQLException("Connection refused"));

        AdminService service = new AdminService(dao);
        AuthResult result = service.authenticate("testadmin", "SamplePass#2026");

        assertEquals(AuthStatus.DATABASE_ERROR, result.status());
        assertFalse(result.isSuccess());
    }

    @Test
    void initializeFirstAdminHashesPasswordAndRefusesDuplicates() throws SQLException {
        AdminDAO dao = mock(AdminDAO.class);
        when(dao.existsAnyAdmin()).thenReturn(false).thenReturn(true);
        when(dao.createInitialAdmin(eq("testadmin"), anyString())).thenReturn(1);

        AdminService service = new AdminService(dao);
        String samplePassword = "SamplePass#2026";
        int createdId = service.initializeFirstAdmin("testadmin", samplePassword);

        assertEquals(1, createdId);
        verify(dao).createInitialAdmin(
                eq("testadmin"),
                argThat(hash -> !samplePassword.equals(hash) && PasswordUtil.verifyPassword(samplePassword, hash)));

        assertThrows(IllegalStateException.class,
                () -> service.initializeFirstAdmin("secondadmin", samplePassword));
    }

    @Test
    void initializeFirstAdminValidatesUsernameAndPasswordStrength() {
        AdminDAO dao = mock(AdminDAO.class);
        AdminService service = new AdminService(dao);

        assertThrows(IllegalArgumentException.class, () -> service.initializeFirstAdmin("ab", "SamplePass#2026"));
        assertThrows(IllegalArgumentException.class, () -> service.initializeFirstAdmin("bad user!", "SamplePass#2026"));
        assertThrows(IllegalArgumentException.class, () -> service.initializeFirstAdmin("testadmin", "short"));
    }
}
