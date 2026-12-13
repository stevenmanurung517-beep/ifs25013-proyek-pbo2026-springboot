package org.delcom.ifs25013springbootdeliverycost.adapter.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BcryptPasswordHasherTest {

    @Test
    void hashIsSaltedAndVerifiable() {
        BcryptPasswordHasher hasher = new BcryptPasswordHasher(4);

        String first = hasher.hash("rahasia123");
        String second = hasher.hash("rahasia123");

        assertNotEquals("rahasia123", first);
        assertNotEquals(first, second);
        assertEquals(60, first.length());
        assertTrue(first.startsWith("$2"));
        assertTrue(hasher.matches("rahasia123", first));
        assertTrue(hasher.matches("rahasia123", second));
        assertFalse(hasher.matches("salah", first));
    }

    @Test
    void defaultConstructorUsesDefaultStrength() {
        BcryptPasswordHasher hasher = new BcryptPasswordHasher();
        String hash = hasher.hash("admin");
        assertTrue(hash.startsWith("$2a$" + BcryptPasswordHasher.DEFAULT_STRENGTH + "$"));
        assertTrue(hasher.matches("admin", hash));
    }
}
