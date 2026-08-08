package com.zja.util;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PasswordUtilTest {
    private static final String SAMPLE_PASSWORD = "unit-test-password";

    @Test
    public void samePasswordProducesDifferentHashes() {
        String first = PasswordUtil.hash(SAMPLE_PASSWORD);
        String second = PasswordUtil.hash(SAMPLE_PASSWORD);

        assertNotEquals(first, second);
        assertTrue(PasswordUtil.isBcryptHash(first));
        assertTrue(PasswordUtil.isBcryptHash(second));
    }

    @Test
    public void correctPasswordMatches() {
        String hash = PasswordUtil.hash(SAMPLE_PASSWORD);

        assertTrue(PasswordUtil.matches(SAMPLE_PASSWORD, hash));
    }

    @Test
    public void wrongPasswordDoesNotMatch() {
        String hash = PasswordUtil.hash(SAMPLE_PASSWORD);

        assertFalse(PasswordUtil.matches("different-test-password", hash));
    }
}
