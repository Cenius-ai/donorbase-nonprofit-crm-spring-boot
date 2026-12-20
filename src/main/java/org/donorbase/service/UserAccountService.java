package org.donorbase.service;

import org.donorbase.domain.User;
import org.donorbase.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Account creation for the sign-up form. The demo account is created by the seeder
 * through exactly the same password-encoder path.
 */
@Service
public class UserAccountService {

    private final UserRepository users;

    public UserAccountService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public boolean emailTaken(String email) {
        return users.existsByEmailIgnoreCase(email);
    }

    @Transactional
    public User register(String email, String displayName, String passwordHash) {
        User user = new User();
        user.setEmail(email.trim().toLowerCase());
        user.setDisplayName(displayName.trim());
        user.setPasswordHash(passwordHash);
        user.setRole("USER");
        return users.save(user);
    }
}
