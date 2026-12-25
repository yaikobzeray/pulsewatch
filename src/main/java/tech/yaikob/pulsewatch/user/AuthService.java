package tech.yaikob.pulsewatch.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import tech.yaikob.pulsewatch.user.dto.*;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder
    ){
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
    }

    public RegisterResponse register(RegisterRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if(appUserRepository.existsByEmailIgnoreCase(email)){
            throw new EmailAlreadyExistsException(email);
        }
        String passwordHash = passwordEncoder.encode(request.password());

        AppUser user = new AppUser(email, passwordHash);
        AppUser savedUser = appUserRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getCreatedAt()
        );
    }

    public LoginResponse login(LoginRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        AppUser user = appUserRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(3600);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("pulsewatch")
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
        return new LoginResponse(token, "Bearer", 3600L);
    }

    public MeResponse getCurrentUser(Jwt jwt){
        String subject = jwt.getSubject();
        assert subject != null;
        Long userId = Long.valueOf(subject);
        AppUser currentUser = appUserRepository.findById(userId).orElseThrow(InvalidCredentialsException::new);

        return new MeResponse(
                currentUser.getId(),
                currentUser.getEmail()
        );

    }

}
