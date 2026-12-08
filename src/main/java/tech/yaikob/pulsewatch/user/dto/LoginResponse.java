package tech.yaikob.pulsewatch.user.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        Long expiresInSeconds
) {
}
