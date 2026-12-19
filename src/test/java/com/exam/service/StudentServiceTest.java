package com.exam.service;

import com.exam.dao.StudentDAO;
import com.exam.model.Student;
import com.exam.service.StudentService.AuthResult;
import com.exam.service.StudentService.AuthStatus;
import com.exam.service.StudentService.RegistrationResult;
import com.exam.service.StudentService.RegistrationStatus;
import com.exam.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentServiceTest {

    @Test
    void registerValidatesFieldsBeforeDatabaseAccess() throws SQLException {
        StudentDAO dao = mock(StudentDAO.class);
        StudentService service = new StudentService(dao);

        assertEquals(RegistrationStatus.VALIDATION_ERROR,
                service.register("A", "student@example.com", "student01", "Pass#2026", "Pass#2026").status());
        assertEquals(RegistrationStatus.VALIDATION_ERROR,
                service.register("Test Student", "bad-email", "student01", "Pass#2026", "Pass#2026").status());
        assertEquals(RegistrationStatus.VALIDATION_ERROR,
                service.register("Test Student", "student@example.com", "bad user!", "Pass#2026", "Pass#2026").status());
        assertEquals(RegistrationStatus.VALIDATION_ERROR,
                service.register("Test Student", "student@example.com", "student01", "short", "short").status());
        assertEquals(RegistrationStatus.VALIDATION_ERROR,
                service.register("Test Student", "student@example.com", "student01", "Pass#2026", "Mismatch#2026").status());

        verify(dao, never()).createStudent(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void registerRejectsDuplicateEmailAndDuplicateUsername() throws SQLException {
        StudentDAO dao = mock(StudentDAO.class);
        when(dao.existsByEmail("student@example.com")).thenReturn(true).thenReturn(false);
        when(dao.existsByUsername("student01")).thenReturn(true);

        StudentService service = new StudentService(dao);

        RegistrationResult dupEmail = service.register(
                "Test Student", "Student@Example.com", "student01", "SamplePass#2026", "SamplePass#2026");
        assertEquals(RegistrationStatus.DUPLICATE_EMAIL, dupEmail.status());
        assertFalse(dupEmail.isSuccess());

        RegistrationResult dupUser = service.register(
                "Test Student", "Student@Example.com", "student01", "SamplePass#2026", "SamplePass#2026");
        assertEquals(RegistrationStatus.DUPLICATE_USERNAME, dupUser.status());
        assertFalse(dupUser.isSuccess());
    }

    @Test
    void registerHandlesUniqueConstraintRaceGracefully() throws SQLException {
        StudentDAO dao = mock(StudentDAO.class);
        when(dao.existsByEmail("student@example.com")).thenReturn(false);
        when(dao.existsByUsername("student01")).thenReturn(false);
        when(dao.createStudent(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new SQLIntegrityConstraintViolationException("Duplicate entry for key 'students.uk_students_username'"));

        StudentService service = new StudentService(dao);
        RegistrationResult result = service.register(
                "Test Student", "student@example.com", "student01", "SamplePass#2026", "SamplePass#2026");

        assertEquals(RegistrationStatus.DUPLICATE_USERNAME, result.status());
    }

    @Test
    void registerHashesPasswordWithBcryptAndSucceeds() throws SQLException {
        StudentDAO dao = mock(StudentDAO.class);
        when(dao.existsByEmail("student@example.com")).thenReturn(false);
        when(dao.existsByUsername("student01")).thenReturn(false);
        when(dao.createStudent(eq("Test Student"), eq("student@example.com"), eq("student01"), anyString()))
                .thenReturn(15);

        StudentService service = new StudentService(dao);
        String samplePassword = "SamplePass#2026";
        RegistrationResult result = service.register(
                " Test Student ", " Student@Example.com ", " student01 ", samplePassword, samplePassword);

        assertTrue(result.isSuccess());
        assertEquals(15, result.student().getId());
        assertEquals("student@example.com", result.student().getEmail());
        verify(dao).createStudent(
                eq("Test Student"),
                eq("student@example.com"),
                eq("student01"),
                argThat(hash -> !samplePassword.equals(hash) && PasswordUtil.verifyPassword(samplePassword, hash)));
    }

    @Test
    void authenticateSucceedsWithValidBcryptPasswordAndRejectsInvalid() throws SQLException {
        StudentDAO dao = mock(StudentDAO.class);
        String samplePassword = "SamplePass#2026";
        Student stored = new Student(
                15,
                "Test Student",
                "student@example.com",
                "student01",
                PasswordUtil.hashPassword(samplePassword),
                Timestamp.from(Instant.now()));

        when(dao.findByUsernameOrEmail("student01")).thenReturn(Optional.of(stored));
        when(dao.findByUsernameOrEmail("student@example.com")).thenReturn(Optional.of(stored));
        when(dao.findByUsernameOrEmail("missing")).thenReturn(Optional.empty());

        StudentService service = new StudentService(dao);

        AuthResult byUsername = service.authenticate(" student01 ", samplePassword);
        assertTrue(byUsername.isSuccess());
        assertEquals(AuthStatus.SUCCESS, byUsername.status());
        assertNotNull(byUsername.student());

        AuthResult byEmail = service.authenticate("student@example.com", samplePassword);
        assertTrue(byEmail.isSuccess());

        AuthResult wrongPass = service.authenticate("student01", "WrongPass#2026");
        assertEquals(AuthStatus.INVALID_CREDENTIALS, wrongPass.status());
        assertNull(wrongPass.student());

        AuthResult missing = service.authenticate("missing", samplePassword);
        assertEquals(AuthStatus.INVALID_CREDENTIALS, missing.status());

        AuthResult blank = service.authenticate("  ", "");
        assertEquals(AuthStatus.VALIDATION_ERROR, blank.status());
    }
}
