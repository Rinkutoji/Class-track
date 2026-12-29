package com.classtrack.config;

import com.classtrack.entity.User;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBootstrapTest {

    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Test
    void createsAnAdminWhoMustChangeThePassword() {
        new AdminBootstrap(users, encoder, "admin", "First-passw0rd").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getMustChangePassword()).isTrue();
        assertThat(encoder.matches("First-passw0rd", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void doesNothingWhenAnAdminExists() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(true);

        new AdminBootstrap(users, encoder, "admin", "First-passw0rd").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void refusesAWeakPassword() {
        assertThatThrownBy(() -> new AdminBootstrap(users, encoder, "admin", "123").run(null))
                .isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any());
    }
}
