package com.ecommerce.user.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthorizationServerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void jwksExposesThePublicKey() throws Exception {
        mockMvc.perform(get("/oauth2/jwks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"));
    }

    @Test
    void discoveryDocumentNamesTheTokenEndpoint() throws Exception {
        mockMvc.perform(get("/.well-known/openid-configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token_endpoint").value("http://localhost:8082/oauth2/token"));
    }

    @Test
    void clientCredentialsGrantIssuesTokenWithServiceRole() throws Exception {
        String body = mockMvc.perform(post("/oauth2/token")
                        .with(httpBasic("service-client", "service-secret"))
                        .param("grant_type", "client_credentials")
                        .param("scope", "products.write"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode json = new ObjectMapper().readTree(body);
        Jwt jwt = jwtDecoder.decode(json.get("access_token").asText());

        assertThat(jwt.<List<String>>getClaim("roles")).containsExactly("SERVICE");
        assertThat(jwt.getClaimAsStringList("scope")).containsExactly("products.write");
    }

    @Test
    void wrongClientSecretIsRejected() throws Exception {
        mockMvc.perform(post("/oauth2/token")
                        .with(httpBasic("service-client", "nope"))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isUnauthorized());
    }
}
