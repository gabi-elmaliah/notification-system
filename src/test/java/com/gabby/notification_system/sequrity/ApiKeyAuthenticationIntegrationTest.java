package com.gabby.notification_system.sequrity;

import com.gabby.notification_system.config.SecurityConfig;
import com.gabby.notification_system.security.ApiKeyAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApiKeyAuthenticationIntegrationTest.TestController.class)
@Import({SecurityConfig.class, ApiKeyAuthenticationIntegrationTest.TestController.class})
class ApiKeyAuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApiKeyAuthenticationService authenticationService;

    @RestController
    static class TestController {

        @GetMapping("/api/test")
        public String test(@AuthenticationPrincipal UUID clientId) {
            return clientId.toString();
        }
    }

    @Test
    void shouldAllowRequestWithValidApiKey() throws Exception {

        // Arrange
        String apiKey = "valid-api-key";
        UUID clientId = UUID.randomUUID();

        when(authenticationService.authenticate(apiKey))
                .thenReturn(clientId);

        // Act & Assert
        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer " + apiKey))
                .andExpect(status().isOk())
                .andExpect(content().string(clientId.toString()));
    }

    @Test
    void shouldRejectRequestWithInvalidApiKey() throws Exception {

        // Arrange
        String apiKey = "invalid-api-key";

        when(authenticationService.authenticate(apiKey))
                .thenThrow(new BadCredentialsException("Invalid API key"));

        // Act & Assert
        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer " + apiKey))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequestWithoutAuthorizationHeader() throws Exception {

        mockMvc.perform(get("/api/test"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authenticationService);
    }
    @Test
    void shouldRejectIncorrectAuthorizationFormat() throws Exception {

        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Basic test-api-key"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authenticationService);
    }

}