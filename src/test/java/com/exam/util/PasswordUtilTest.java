package com.exam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashAndVerifyPasswordSucceedsForMatchingPassword() {
        String sampleSecret = "SamplePass#2026";
        String hash = PasswordUtil.hashPassword(sampleSecret);

        assertNotEquals(sampleSecret, hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
        assertTrue(PasswordUtil.verifyPassword(sampleSecret, hash));
    }

    @Test
    void verifyPasswordRejectsWrongOrInvalidInputs() {
        String hash = PasswordUtil.hashPassword("SamplePass#2026");

        assertFalse(PasswordUtil.verifyPassword("WrongPass#2026", hash));
        assertFalse(PasswordUtil.verifyPassword("", hash));
        assertFalse(PasswordUtil.verifyPassword(null, hash));
        assertFalse(PasswordUtil.verifyPassword("SamplePass#2026", null));
        assertFalse(PasswordUtil.verifyPassword("SamplePass#2026", "not-a-valid-bcrypt-hash"));
    }

    @Test
    void hashPasswordRejectsNullOrBlankInput() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword("   "));
    }
}
