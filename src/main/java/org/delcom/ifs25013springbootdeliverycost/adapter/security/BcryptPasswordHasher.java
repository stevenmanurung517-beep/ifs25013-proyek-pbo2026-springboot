package org.delcom.ifs25013springbootdeliverycost.adapter.security;

import org.delcom.ifs25013springbootdeliverycost.domain.repository.IPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Hash password dengan BCrypt (salted & adaptive). Salt dibuat acak per password
 * dan ikut tersimpan di dalam hash (60 karakter).
 */
public class BcryptPasswordHasher implements IPasswordHasher {

    /** Faktor biaya default BCrypt. */
    public static final int DEFAULT_STRENGTH = 10;

    private final BCryptPasswordEncoder encoder;

    public BcryptPasswordHasher() {
        this(DEFAULT_STRENGTH);
    }

    public BcryptPasswordHasher(int strength) {
        this.encoder = new BCryptPasswordEncoder(strength);
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }
}
