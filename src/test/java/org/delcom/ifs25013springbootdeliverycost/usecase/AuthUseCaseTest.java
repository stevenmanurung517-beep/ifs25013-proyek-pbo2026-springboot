package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.adapter.repository.UserRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Role;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTest {

    private UserRepository repository;
    private AuthUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new UserRepository();
        useCase = new AuthUseCase(repository, new FakePasswordHasher());
    }

    @Test
    void registerCreatesUserWithHashedPassword() throws Exception {
        User user = useCase.register("  andi ", "rahasia123", " Andi Pratama ");

        assertEquals("andi", user.getUsername());
        assertEquals("Andi Pratama", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertNotEquals("rahasia123", user.getPasswordHash());
        assertEquals("hashed:rahasia123", user.getPasswordHash());
    }

    @Test
    void registerValidatesInput() throws Exception {
        assertThrows(ValidationException.class, () -> useCase.register(null, "rahasia123", "Andi"));
        assertThrows(ValidationException.class, () -> useCase.register("  ", "rahasia123", "Andi"));
        assertThrows(ValidationException.class, () -> useCase.register("andi", "rahasia123", null));
        assertThrows(ValidationException.class, () -> useCase.register("andi", "rahasia123", "  "));
        assertThrows(ValidationException.class, () -> useCase.register("andi", null, "Andi"));
        ValidationException shortPassword =
                assertThrows(ValidationException.class, () -> useCase.register("andi", "1234567", "Andi"));
        assertEquals("Password minimal 8 karakter", shortPassword.getMessage());

        useCase.register("andi", "12345678", "Andi");
        ValidationException duplicate =
                assertThrows(ValidationException.class, () -> useCase.register("ANDI", "rahasia123", "Lain"));
        assertEquals("Username sudah dipakai", duplicate.getMessage());
    }

    @Test
    void loginSucceedsWithCorrectCredentials() throws Exception {
        useCase.register("andi", "rahasia123", "Andi");
        assertEquals("andi", useCase.login(" andi ", "rahasia123").getUsername());
    }

    @Test
    void loginRejectsInvalidCredentials() throws Exception {
        useCase.register("andi", "rahasia123", "Andi");

        assertThrows(ValidationException.class, () -> useCase.login(null, "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.login("  ", "rahasia123"));
        assertThrows(ValidationException.class, () -> useCase.login("andi", null));
        assertThrows(ValidationException.class, () -> useCase.login("andi", ""));
        ValidationException unknown =
                assertThrows(ValidationException.class, () -> useCase.login("tidakada", "rahasia123"));
        assertEquals("Username atau password salah", unknown.getMessage());
        ValidationException wrong =
                assertThrows(ValidationException.class, () -> useCase.login("andi", "salah-salah"));
        assertEquals("Username atau password salah", wrong.getMessage());
    }

    @Test
    void ensureRootAdminCreatesOnceAndIsIdempotent() throws Exception {
        User first = useCase.ensureRootAdmin(" admin ", "admin");
        User second = useCase.ensureRootAdmin("admin", "admin");

        assertEquals(Role.ADMIN, first.getRole());
        assertEquals(first.getId(), second.getId());
        assertEquals(1, repository.findAll().size());
        assertTrue(first.isAdmin());
    }

    @Test
    void ensureRootAdminValidatesConfiguration() {
        assertThrows(ValidationException.class, () -> useCase.ensureRootAdmin(null, "admin"));
        assertThrows(ValidationException.class, () -> useCase.ensureRootAdmin("  ", "admin"));
        assertThrows(ValidationException.class, () -> useCase.ensureRootAdmin("admin", null));
        assertThrows(ValidationException.class, () -> useCase.ensureRootAdmin("admin", ""));
    }
}
