package com.classtrack.repository;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    Page<User> findByRole(Role role, Pageable pageable);

    /**
     * Locks the account row until the transaction ends and returns the current password
     * hash. Sign in, refresh, sign out and password change all take this lock first, so
     * none of them can slip a new session past another. Use with READ_COMMITTED.
     */
    @Query(value = "select password_hash from users where id = :id for update", nativeQuery = true)
    Optional<String> lockForSessionChange(@Param("id") Long id);

    /** The same lock for sign-in. Empty when the account was deactivated meanwhile. */
    @Query(value = "select password_hash from users where id = :id and status = 'ACTIVE' for update",
            nativeQuery = true)
    Optional<String> lockActiveForSignIn(@Param("id") Long id);
}
