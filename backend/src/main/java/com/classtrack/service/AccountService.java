package com.classtrack.service;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.ActiveStatus;
import com.classtrack.entity.enums.Role;
import com.classtrack.exception.BusinessRuleException;
import com.classtrack.exception.DuplicateResourceException;
import com.classtrack.exception.ResourceNotFoundException;
import com.classtrack.repository.UserRepository;
import com.classtrack.security.CurrentUser;
import com.classtrack.util.Text;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/** Rules shared by teacher and student accounts. */
@Service
public class AccountService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final RefreshTokenService refreshTokens;
    private final AuditService audit;

    public AccountService(UserRepository users, PasswordEncoder passwords, RefreshTokenService refreshTokens,
                          AuditService audit) {
        this.users = users;
        this.passwords = passwords;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
    }

    /** The password is temporary: the account must change it at the first sign-in. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public User create(Role role, String username, String password, String fullName, String email,
                       String phone) {
        if (users.existsByUsername(username)) {
            throw new DuplicateResourceException("The username " + username + " is already used");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwords.encode(password));
        user.setRole(role);
        applyContact(user, fullName, email, phone);
        return users.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void applyContact(User user, String fullName, String email, String phone) {
        String newEmail = Text.blankToNull(email);
        if (newEmail != null && !newEmail.equalsIgnoreCase(user.getEmail()) && users.existsByEmail(newEmail)) {
            throw new DuplicateResourceException("The email " + newEmail + " is already used");
        }
        user.setFullName(fullName.strip());
        user.setEmail(newEmail);
        user.setPhone(Text.blankToNull(phone));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void setStatus(CurrentUser actor, Long userId, ActiveStatus status) {
        User user = lockedAccount(userId);
        user.setStatus(status);
        if (status == ActiveStatus.INACTIVE) {
            user.endAccessTokens();
            refreshTokens.revokeAll(userId);
        }
        audit.record(actor, "ACCOUNT_STATUS", "User", userId, Map.of("status", status));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void resetPassword(CurrentUser actor, Long userId, String password) {
        User user = lockedAccount(userId);
        user.setPasswordHash(passwords.encode(password));
        user.setMustChangePassword(true);
        user.endAccessTokens();
        refreshTokens.revokeAll(userId);
        audit.record(actor, "PASSWORD_RESET", "User", userId, Map.of());
    }

    /**
     * Locks the account like sign-in does, so a sign-in running at the same moment cannot
     * keep a session. Administrator accounts are left alone, so nobody can lock out the school.
     */
    private User lockedAccount(Long userId) {
        users.lockForSessionChange(userId).orElseThrow(() -> new ResourceNotFoundException("Account", userId));
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account", userId));
        if (user.getRole() == Role.ADMIN) {
            throw new BusinessRuleException("Administrator accounts cannot be changed here");
        }
        return user;
    }
}
