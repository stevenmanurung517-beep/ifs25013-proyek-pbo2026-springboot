package org.delcom.ifs25013springbootdeliverycost.usecase;

import org.delcom.ifs25013springbootdeliverycost.domain.repository.IPasswordHasher;

/** Hasher palsu deterministik (tanpa BCrypt) agar unit test use case cepat. */
public class FakePasswordHasher implements IPasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return hash(rawPassword).equals(passwordHash);
    }
}
