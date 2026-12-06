package tech.yaikob.pulsewatch.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tech.yaikob.pulsewatch.user.dto.RegisterRequest;
import tech.yaikob.pulsewatch.user.dto.RegisterResponse;

import java.util.Locale;

@Service
public class AuthService {
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder
    ){
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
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

}
