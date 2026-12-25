package tech.yaikob.pulsewatch.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tech.yaikob.pulsewatch.user.AuthController;
import tech.yaikob.pulsewatch.user.AuthService;
import tech.yaikob.pulsewatch.user.EmailAlreadyExistsException;
import tech.yaikob.pulsewatch.user.dto.LoginRequest;
import tech.yaikob.pulsewatch.user.dto.LoginResponse;
import tech.yaikob.pulsewatch.user.dto.RegisterRequest;
import tech.yaikob.pulsewatch.user.dto.RegisterResponse;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import java.time.Instant;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(AuthController.class)
public class AuthControllerTest {
    @Autowired
    MockMvcTester mvc;
    @MockitoBean
    AuthService authService;

    @Test
    void register_returns201_whenRegistrationIsSuccessful() {
        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "MyStrongPassword123"
        );

        RegisterResponse response = new RegisterResponse(
                1L,
                "test@example.com",
                Instant.parse("2026-12-06T08:41:58Z")
        );

        when(authService.register(request)).thenReturn(response);

        assertThat(mvc.post()
                .uri("/api/auth/register")
                .contentType("application/json")
                .content("""
                        {
                            "email": "test@example.com",
                            "password": "MyStrongPassword123"
                        }
                        """))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        {
                            "id": 1,
                            "email": "test@example.com",
                            "createdAt": "2026-12-06T08:41:58Z"
                        }
                        """);
    }

    @Test
    void register_returns400_whenEmailIsInvalid() {
        assertThat(mvc.post()
                .uri("/api/auth/register")
                .contentType("application/json")
                .content("""
                        {
                            "email": "invalid-email",
                            "password": "MyStrongPassword123"
                        }
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST);

        verifyNoInteractions(authService);
    }

    @Test
    void register_returns409_whenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest(
                "test@example.com",
                "MyStrongPassword123"
        );
        when(authService.register(request))
                .thenThrow(new EmailAlreadyExistsException("test@example.com"));
        assertThat(mvc.post()
                .uri("/api/auth/register")
                .contentType("application/json")
                .content("""
                        {
                            "email": "test@example.com",
                            "password": "MyStrongPassword123"
                        }
                        """)
        ).hasStatus(HttpStatus.CONFLICT);

    }

//    @Test
//    void login_returns200_whenLoggedInSuccessfully() {
//        LoginRequest request = new LoginRequest(
//                "test@example.com",
//                "MyStrongPassword123"
//        );
//        LoginResponse response = new LoginResponse(
//                "token",
//                "type",
//                3600L
//
//        );
//        when(authService.login(request)).thenReturn(response);
//        assertThat(mvc.post().uri("/api/auth/login").contentType("application/json")
//                .content("""
//                        {
//                            "email": "test@example.com",
//                            "password": "MyStrongPassword123"
//                        }
//                        """)).hasStatus(HttpStatus.OK)
//                .bodyJson()
//                .isLenientlyEqualTo("""
//                        {
//                            "accessToken":"token",
//                            "tokenType":"type",
//                            "expiresInSeconds":3600L
//                        }
//                        """);
//    }


}
