package org.delcom.ifs25013springbootdeliverycost.domain.repository;

import org.delcom.ifs25013springbootdeliverycost.domain.entity.Role;
import org.delcom.ifs25013springbootdeliverycost.domain.entity.User;

import java.util.Optional;

/**
 * Port penyimpanan pengguna.
 */
public interface IUserRepository extends IRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    User saveNew(String username, String passwordHash, String fullName, Role role);
}
