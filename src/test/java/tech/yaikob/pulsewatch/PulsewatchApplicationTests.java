package tech.yaikob.pulsewatch;

import org.springframework.http.MediaType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.http.HttpHeaders;


@SpringBootTest(properties = {
		"pulsewatch.scheduler.enabled=false",
		"pulsewatch.jwt.secret=VGhpc0lzQVRlc3RTZWNyZXRLZXlGb3JQdWxzZVdhdGNoMTIzNDU2"
})
@AutoConfigureMockMvc
@Testcontainers
class PulsewatchApplicationTests {
	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
    MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

	private String registerAndLogin() throws Exception{
		String email = "integration@example.com";
		String password = "TestPassword123!";

		// Register
		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                            {
                              "email": "%s",
                              "password": "%s"
                            }
                            """.formatted(email, password)))
				.andExpect(status().isCreated());
		// Login
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                            {
                              "email": "%s",
                              "password": "%s"
                            }
                            """.formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn();

		return objectMapper.readTree(
				loginResult.getResponse().getContentAsString()
		).get("accessToken").asString();
	}

	@Test
	void monitorLifecycle() throws Exception{
		String token = registerAndLogin();
//		Create Monitor
		MvcResult result = mockMvc.perform(post("/api/monitors")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                {
                  "name": "Google",
                  "url": "https://google.com",
                  "checkIntervalSeconds": 60
                }
                """))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.name").value("Google"))
				.andExpect(jsonPath("$.active").value(true))
				.andReturn();
		String responseBody = result.getResponse().getContentAsString();
		long monitorId = objectMapper.readTree(responseBody).get("id").asLong();

//		Get monitor by id
		mockMvc.perform(get("/api/monitors/{id}",monitorId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(monitorId))
				.andExpect(jsonPath("$.name").value("Google"))
				.andExpect(jsonPath("$.url").value("https://google.com"));

//      Update monitor
		mockMvc.perform(put("/api/monitors/{id}", monitorId)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                        {
                          "name": "Google Updated",
                          "url": "https://google.com",
                          "checkIntervalSeconds": 120
                        }
                        """))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(monitorId))
				.andExpect(jsonPath("$.name").value("Google Updated"))
				.andExpect(jsonPath("$.checkIntervalSeconds").value(120));

//        Get all monitors
		mockMvc.perform(get("/api/monitors")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(monitorId))
				.andExpect(jsonPath("$[0].name").value("Google Updated"));
//		Delete monitor
		mockMvc.perform(delete("/api/monitors/{id}", monitorId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNoContent());
//		verify delete
		mockMvc.perform(get("/api/monitors/{id}", monitorId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNotFound());
//invalid post return 400
		mockMvc.perform(post("/api/monitors")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
                        {
                          "name": "",
                          "url": "https://google.com",
                          "checkIntervalSeconds": 60
                        }
                        """))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validation Failed"));

	}
	@Test
	void shouldReturn401WhenAccessingMonitorsWithoutToken() throws Exception {
		mockMvc.perform(get("/api/monitors"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(
						MediaType.APPLICATION_PROBLEM_JSON
				))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("Unauthorized"));
	}

	@Test
	void shouldReturn401WhenAccessingMonitorsWithInvalidToken() throws Exception {
		mockMvc.perform(get("/api/monitors")
						.header(HttpHeaders.AUTHORIZATION, "Bearer garbage-token"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(
						MediaType.APPLICATION_PROBLEM_JSON
				))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("Unauthorized"));
	}


}
