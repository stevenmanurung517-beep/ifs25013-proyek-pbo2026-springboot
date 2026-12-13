package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.adapter.repository.UserRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.Role;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserUseCaseTest {

    private UserRepository repository;
    private UserUseCase useCase;
    private User user;

    @BeforeEach
    void setUp() {
        repository = new UserRepository();
        useCase = new UserUseCase(repository, new FakePasswordHasher());
        user = repository.saveNew("andi", "hashed:lama12345", "Andi", Role.USER);
    }

    @Test
    void listAndGetUsers() throws Exception {
        assertEquals(1, useCase.listUsers().size());
        assertEquals("andi", useCase.getUser(user.getId()).getUsername());
        EntityNotFoundException notFound = assertThrows(EntityNotFoundException.class, () -> useCase.getUser(99));
        assertEquals(99, notFound.getId());
    }

    @Test
    void updateProfileChangesNameAndOptionalPassword() throws Exception {
        useCase.updateProfile(user.getId(), " Andi Baru ", null);
        assertEquals("Andi Baru", user.getFullName());
        assertEquals("hashed:lama12345", user.getPasswordHash());

        useCase.updateProfile(user.getId(), "Andi Baru", "   ");
        assertEquals("hashed:lama12345", user.getPasswordHash());

        useCase.updateProfile(user.getId(), "Andi Baru", "passwordbaru");
        assertEquals("hashed:passwordbaru", user.getPasswordHash());
    }

    @Test
    void updateProfileValidatesInput() {
        assertThrows(ValidationException.class, () -> useCase.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(user.getId(), "  ", null));
        ValidationException shortPassword =
                assertThrows(ValidationException.class, () -> useCase.updateProfile(user.getId(), "Andi", "pendek"));
        assertEquals("Password minimal 8 karakter", shortPassword.getMessage());
        assertEquals("Andi", user.getFullName());
        assertEquals("hashed:lama12345", user.getPasswordHash());
        assertThrows(EntityNotFoundException.class, () -> useCase.updateProfile(99, "Andi", null));
    }

    @Test
    void updatePhotoStoresPath() throws Exception {
        useCase.updatePhoto(user.getId(), "profiles/a.png");
        assertEquals("profiles/a.png", user.getPhotoPath());

        assertThrows(ValidationException.class, () -> useCase.updatePhoto(user.getId(), null));
        assertThrows(ValidationException.class, () -> useCase.updatePhoto(user.getId(), "  "));
        assertThrows(EntityNotFoundException.class, () -> useCase.updatePhoto(99, "profiles/a.png"));
    }
}
