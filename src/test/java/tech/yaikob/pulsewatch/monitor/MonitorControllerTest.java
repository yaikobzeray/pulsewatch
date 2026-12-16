package tech.yaikob.pulsewatch.monitor;

import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tech.yaikob.pulsewatch.monitor.dto.MonitorRequest;
import tech.yaikob.pulsewatch.monitor.dto.MonitorResponse;
import tech.yaikob.pulsewatch.security.RestAccessDeniedHandler;
import tech.yaikob.pulsewatch.security.RestAuthenticationEntryPoint;
import tech.yaikob.pulsewatch.security.SecurityConfig;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(MonitorController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        MonitorControllerTest.TestSecurityConfiguration.class})
public class MonitorControllerTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityConfiguration {
    }

    @Autowired
    MockMvcTester mvc;
    @MockitoBean
    MonitorService monitorService;
    @MockitoBean
    JwtDecoder jwtDecoder;
    private static final Long USER_ID = 1L;

    @Test
    void getMonitorById_return200_whenMonitorExists() {
        MonitorResponse response = new MonitorResponse(
                1L, "Google",
                "https://google.com", true,
                120, Instant.now()
        );

        when(monitorService.getMonitorById(1L, USER_ID)).thenReturn(response);

        assertThat(mvc.get().uri("/api/monitors/1").with(jwt().jwt(token -> token.subject("1")))
                )
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                {
                    "id": 1,
                    "name": "Google",
                    "url": "https://google.com",
                    "active": true,
                    "checkIntervalSeconds": 120
                }
                """);
    }

    @Test
    void getMonitorById_return404_whenMonitorDoesnotExist() {
        when(monitorService.getMonitorById(999L,USER_ID)).thenThrow(new MonitorNotFoundException(999L));
        assertThat(mvc.get().uri("/api/monitors/999").with(jwt().jwt(token -> token.subject("1")))).hasStatus(HttpStatus.NOT_FOUND).bodyJson().isLenientlyEqualTo(
                """
                        {
                         "status": 404,
                         "title": "Monitor Not Found",
                         "detail": "Monitor with ID 999 was not found.",
                         "instance": "/api/monitors/999"
                        }
                        """
        );

        verify(monitorService).getMonitorById(999L,USER_ID);
    }

    @Test
    void createMonitor_return201_whenMonitorDoesCorrect(){
        MonitorResponse response = new MonitorResponse(
                1L,
                "Google",
                "https://google.com",
                true,
                120,
                Instant.now()
        );
        MonitorRequest monitorRequest = new MonitorRequest("Google",
                "https://google.com",
                120);
        when(monitorService.createMonitor(monitorRequest,USER_ID)).thenReturn(response);
        assertThat(mvc.post()
                .uri("/api/monitors").with(jwt().jwt(token -> token.subject("1")))
                .contentType(String.valueOf(MediaType.APPLICATION_JSON))
                .content("""
                {
                    "name": "Google",
                    "url": "https://google.com",
                    "checkIntervalSeconds": 120
                }
                """))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "/api/monitors/1")
                .bodyJson()
                .isLenientlyEqualTo("""
                {
                    "id": 1,
                    "name": "Google",
                    "url": "https://google.com",
                    "active": true,
                    "checkIntervalSeconds": 120
                }
                """);
    }
    @Test
    void createMonitor_returns400_whenNameIsBlank(){
        assertThat(mvc.post().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name":"",
                "url":"https://google.com",
                "checkIntervalSeconds":120
                }""")).hasStatus(HttpStatus.BAD_REQUEST);


    }
    @Test
    void createMonitor_returns400_whenNameIsLong(){
        assertThat(mvc.post().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                "url":"https://google.com",
                "checkIntervalSeconds":120
                }""")).hasStatus(HttpStatus.BAD_REQUEST);


    }
    @Test
    void creatMonitor_return400_whenUrlIsIncorrect(){
        assertThat(mvc.post().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name":"Facebook",
                "url":"www.facebook.com",
                "checkIntervalSeconds":120
                }""")).hasStatus(HttpStatus.BAD_REQUEST);

    }
    @Test
    void creatMonitor_return400_whenIntSecIsIncorrect(){
        assertThat(mvc.post().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name":"Facebook",
                "url":"https://facebook.com",
                "checkIntervalSeconds":"abc"
                }""")).hasStatus(HttpStatus.BAD_REQUEST);

    }
    @Test
    void creatMonitor_return400_whenIntSecIsSmall(){
        assertThat(mvc.post().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name":"Facebook",
                "url":"https://facebook.com",
                "checkIntervalSeconds":0
                }""")).hasStatus(HttpStatus.BAD_REQUEST);

    }
    @Test
    void getAllMonitors_return200_whenMonitorExist(){
        List<MonitorResponse> responses = List.of(
                new MonitorResponse(1L, "Google", "https://google.com",
                        true, 120, Instant.now()),
                new MonitorResponse(2L, "GitHub", "https://github.com",
                        true, 60, Instant.now())
        );
        when(monitorService.getAllMonitors(USER_ID)).thenReturn(responses);
        assertThat(mvc.get().uri("/api/monitors").with(jwt().jwt(token -> token.subject("1")))).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                [
                   {
                     "id": 1,
                     "name": "Google",
                     "url": "https://google.com",
                     "active": true,
                     "checkIntervalSeconds": 120
                   },
                   {
                     "id": 2,
                     "name": "GitHub",
                     "url": "https://github.com",
                     "active": true,
                     "checkIntervalSeconds": 60
                   }
                 ]""");
    }

    @Test
    void updateMonitor_returns200_whenMonitorUpdated(){
        MonitorResponse response = new MonitorResponse(
                1L,
                "Google Updated",
                "https://google.com",
                true,
                120,
                Instant.now()
        );

        MonitorRequest request = new MonitorRequest(
                "Google Updated",
                "https://google.com",
                120
        );
        when(monitorService.updateMonitor(1L,request,USER_ID)).thenReturn(response);
        assertThat(mvc.put().uri("/api/monitors/1").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
                {
                "name": "Google Updated",
                       "url": "https://google.com",
                       "checkIntervalSeconds": 120
                }""")).hasStatusOk().bodyJson().isLenientlyEqualTo(
                """
                        {
                    "id": 1,
                    "name": "Google Updated",
                    "url": "https://google.com",
                    "active": true,
                    "checkIntervalSeconds": 120
                        }""");

        verify(monitorService).updateMonitor(1L,request,USER_ID);
    }

    @Test
    void updateMonitor_returns404x_whenIdNotFound(){
        when(monitorService.updateMonitor(eq(11L), any(MonitorRequest.class), eq(USER_ID)))
                .thenThrow(new MonitorNotFoundException(11L));
        assertThat(mvc.put().uri("/api/monitors/11").with(jwt().jwt(token -> token.subject("1")))
                .contentType(String.valueOf(MediaType.APPLICATION_JSON))
                .content("""
                    {
                        "name": "Google Updated",
                        "url": "https://google.com",
                        "checkIntervalSeconds": 120
                    }"""))
                .hasStatus(HttpStatus.NOT_FOUND);
        verify(monitorService).updateMonitor(eq(11L), any(MonitorRequest.class), eq(USER_ID));
    }

    @Test
    void updateMonitor_returns400_whenNameIsBlank(){
        assertThat(mvc.put().uri("/api/monitors/1").with(jwt().jwt(token -> token.subject("1"))).contentType(String.valueOf(MediaType.APPLICATION_JSON)).content("""
              
                {
                 "name": "",
                 "url": "https://google.com",
                 "checkIntervalSeconds": 120
                }""")).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(monitorService)    ;
    }


    @Test
    void deleteMonitor_return204_whenMonitorDoesExist(){
    when(monitorService.deleteMonitor(1L,USER_ID)).thenReturn(true);
    assertThat(mvc.delete().uri("/api/monitors/1").with(jwt().jwt(token -> token.subject("1")))).hasStatus(HttpStatus.NO_CONTENT);
    verify(monitorService).deleteMonitor(1L,USER_ID);
    }

    @Test
    void deleteMonitor_return404_whenMonitorDoesNotExist(){
        when(monitorService.deleteMonitor(999999L,USER_ID))
                .thenThrow(new MonitorNotFoundException(999999L));
        assertThat(mvc.delete().uri("/api/monitors/999999").with(jwt().jwt(token -> token.subject("1")))).hasStatus(HttpStatus.NOT_FOUND);
        verify(monitorService).deleteMonitor(999999L,USER_ID);
    }
    @Test
    void getActiveMonitors_returns200_whenActiveMonitorsExist(){
        List<MonitorResponse> responses = List.of(
                new MonitorResponse(
                        1L, "Google", "https://google.com",
                        true, 120, Instant.now()
                ),
                new MonitorResponse(
                        2L, "GitHub", "https://github.com",
                        true, 60, Instant.now()
                )
        );

        when(monitorService.getActiveMonitors(USER_ID)).thenReturn(responses);
        assertThat(mvc.get().uri("/api/monitors/active").with(jwt().jwt(token -> token.subject("1")))).hasStatus(HttpStatus.OK).bodyJson().isLenientlyEqualTo(
                """
                        [
                          {
                            "id": 1,
                            "name": "Google",
                            "url": "https://google.com",
                            "active": true,
                            "checkIntervalSeconds": 120
                          },
                          {
                            "id": 2,
                            "name": "GitHub",
                            "url": "https://github.com",
                            "active": true,
                            "checkIntervalSeconds": 60
                          }
                        ]"""
        );


    }

}
