package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.Role;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;
import org.delcom.ifs25013springbootdeliverycost.domain.exception.ValidationException;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IPasswordHasher;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IUserRepository;

/**
 * Use case autentikasi: registrasi, login, dan seed akun root admin.
 */
public class AuthUseCase {

    /** Panjang minimal password. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;

    public AuthUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public User register(String username, String password, String fullName) throws ValidationException {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username tidak boleh kosong");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password minimal " + MIN_PASSWORD_LENGTH + " karakter");
        }
        if (userRepository.findByUsername(username.trim()).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        return userRepository.saveNew(
                username.trim(),
                passwordHasher.hash(password),
                fullName.trim(),
                Role.USER
        );
    }

    public User login(String username, String password) throws ValidationException {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username tidak boleh kosong");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password tidak boleh kosong");
        }
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new ValidationException("Username atau password salah"));
        if (!passwordHasher.matches(password, user.getPasswordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    /**
     * Memastikan akun admin default dari konfigurasi .env tersedia.
     */
    public User ensureRootAdmin(String rootUsername, String rootPassword) throws ValidationException {
        if (rootUsername == null || rootUsername.trim().isEmpty()) {
            throw new ValidationException("ROOT_USERNAME tidak boleh kosong");
        }
        if (rootPassword == null || rootPassword.isEmpty()) {
            throw new ValidationException("ROOT_PASSWORD tidak boleh kosong");
        }
        return userRepository.findByUsername(rootUsername.trim())
                .orElseGet(() -> userRepository.saveNew(
                        rootUsername.trim(),
                        passwordHasher.hash(rootPassword),
                        "Administrator",
                        Role.ADMIN
                ));
    }
}
