package org.delcom.ifs25013springbootdeliverycost.domain.repository;

/**
 * Port hashing password. Implementasi nyata memakai BCrypt (salted) di layer adapter,
 * sehingga domain dan use case tidak bergantung pada library keamanan apa pun.
 */
public interface IPasswordHasher {

    /** Menghasilkan hash (dengan salt acak) dari password mentah. */
    String hash(String rawPassword);

    /** Memeriksa apakah password mentah cocok dengan hash tersimpan. */
    boolean matches(String rawPassword, String passwordHash);
}
