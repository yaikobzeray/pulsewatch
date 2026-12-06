package tech.yaikob.pulsewatch.user.dto;

import java.time.Instant;

public record RegisterResponse(
        Long id,
        String email,
        Instant createdAt
) {
}
