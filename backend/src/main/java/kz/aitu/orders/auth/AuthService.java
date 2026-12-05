package kz.aitu.orders.auth;

import kz.aitu.orders.auth.api.AuthResponse;
import kz.aitu.orders.auth.api.UserResponse;
import kz.aitu.orders.common.ConflictException;
import kz.aitu.orders.common.NotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtTokenService tokens;

    public AuthService(UserAccountRepository accounts, PasswordEncoder passwords, JwtTokenService tokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public AuthResponse register(String email, String displayName, String password) {
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (accounts.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        UserAccount account = accounts.save(new UserAccount(
                normalizedEmail,
                displayName,
                passwords.encode(password),
                Role.CUSTOMER));
        return response(account);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String email, String password) {
        UserAccount account = accounts.findByEmailIgnoreCase(email.strip())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwords.matches(password, account.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return response(account);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String subject) {
        UUID id;
        try {
            id = UUID.fromString(subject);
        } catch (IllegalArgumentException exception) {
            throw new BadCredentialsException("Invalid token subject", exception);
        }
        return accounts.findById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User", id));
    }

    private AuthResponse response(UserAccount account) {
        JwtTokenService.IssuedToken token = tokens.issue(account);
        return new AuthResponse(
                token.value(),
                "Bearer",
                token.expiresInSeconds(),
                UserResponse.from(account));
    }
}

