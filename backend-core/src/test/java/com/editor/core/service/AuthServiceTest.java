package com.editor.core.service;

import com.editor.core.dto.AuthRequest;
import com.editor.core.dto.AuthResponse;
import com.editor.core.dto.RegisterRequest;
import com.editor.core.model.jpa.User;
import com.editor.core.repository.jpa.UserRepository;
import com.editor.core.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_persistsEncodedUserAndReturnsJwt() {
        RegisterRequest req = new RegisterRequest("alice", "alice@example.com", "secret123");
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        Authentication auth = new UsernamePasswordAuthenticationToken("alice", null, Collections.emptyList());
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(tokenProvider.generateToken(eq(auth), anyString())).thenReturn("jwt-token-123");

        AuthResponse res = authService.register(req);

        assertEquals("jwt-token-123", res.getToken());
        assertEquals("Bearer", res.getTokenType());
        assertEquals("alice", res.getUsername());
        assertEquals("alice@example.com", res.getEmail());
        assertNotNull(res.getUserId());
        verify(userRepository).save(argThat(u -> "$2a$encoded".equals(u.getPasswordHash())));
    }

    @Test
    void register_duplicateUsernameOrEmail_throwsIllegalArgument() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new RegisterRequest("alice", "a@b.com", "secret123")));

        when(userRepository.existsByUsername("bob")).thenReturn(false);
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new RegisterRequest("bob", "taken@example.com", "secret123")));
    }

    @Test
    void login_validCredentials_returnsToken() {
        User user = User.builder().id("u-1").username("alice").email("alice@example.com").passwordHash("hash").build();
        Authentication auth = new UsernamePasswordAuthenticationToken("alice", null, Collections.emptyList());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findByUsername("alice@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(tokenProvider.generateToken(auth, "u-1")).thenReturn("jwt-login");

        AuthResponse res = authService.login(new AuthRequest("alice@example.com", "secret123"));

        assertEquals("jwt-login", res.getToken());
        assertEquals("u-1", res.getUserId());
        assertEquals("alice", res.getUsername());
    }

    @Test
    void login_invalidCredentials_propagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new AuthRequest("alice", "wrong")));
    }
}
