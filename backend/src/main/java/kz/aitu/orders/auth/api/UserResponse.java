package kz.aitu.orders.auth.api;

import kz.aitu.orders.auth.Role;
import kz.aitu.orders.auth.UserAccount;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String email, String displayName, Role role, Instant createdAt) {
    public static UserResponse from(UserAccount account) {
        return new UserResponse(
                account.getId(),
                account.getEmail(),
                account.getDisplayName(),
                account.getRole(),
                account.getCreatedAt());
    }
}

