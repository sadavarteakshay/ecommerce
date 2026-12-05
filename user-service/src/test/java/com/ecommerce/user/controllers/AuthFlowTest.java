package com.ecommerce.user.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.user.entities.SessionEntity;
import com.ecommerce.user.entities.UserEntity;
import com.ecommerce.user.repositories.RoleRepository;
import com.ecommerce.user.repositories.SessionRepository;
import com.ecommerce.user.repositories.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** End-to-end auth flows through the HTTP layer: signup, login, validate, logout and failure cases. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthFlowTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SessionRepository sessionRepository;

    @Autowired
    private JwtDecoder jwtDecoder;

    private void signup(String email) throws Exception {
        mockMvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"name\":\"Asha\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JSON.readTree(body).get("token").asText();
    }

    private org.springframework.test.web.servlet.ResultActions call(String path, String token) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    @Test
    void signupLoginValidateReturnsTheUser() throws Exception {
        signup("asha@example.com");
        String token = login("asha@example.com", "secret123");

        call("/auth/validate", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("USER"));
    }

    @Test
    void loginIgnoresEmailCase() throws Exception {
        signup("asha@example.com");

        assertThat(login("ASHA@Example.COM", "secret123")).isNotBlank();
    }

    @Test
    void logoutMakesTheTokenInvalid() throws Exception {
        signup("asha@example.com");
        String token = login("asha@example.com", "secret123");

        call("/auth/logout", token).andExpect(status().isNoContent());

        call("/auth/validate", token).andExpect(status().isUnauthorized());
    }

    @Test
    void loggingOutTwiceFailsTheSecondTime() throws Exception {
        signup("asha@example.com");
        String token = login("asha@example.com", "secret123");
        call("/auth/logout", token).andExpect(status().isNoContent());

        call("/auth/logout", token).andExpect(status().isUnauthorized());
    }

    @Test
    void garbageAndTamperedTokensAreRejected() throws Exception {
        signup("asha@example.com");
        String token = login("asha@example.com", "secret123");

        call("/auth/validate", "not-a-jwt").andExpect(status().isUnauthorized());
        call("/auth/validate", token.substring(0, token.length() - 3) + "abc").andExpect(status().isUnauthorized());
    }

    @Test
    void expiredSessionIsRejectedEvenWithAValidSignature() throws Exception {
        signup("asha@example.com");
        String token = login("asha@example.com", "secret123");
        String jti = jwtDecoder.decode(token).getId();
        SessionEntity session = sessionRepository.findByTokenId(jti).orElseThrow();
        session.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        sessionRepository.saveAndFlush(session);

        call("/auth/validate", token).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownEmailAndWrongPasswordGiveTheSameError() throws Exception {
        signup("asha@example.com");

        String unknown = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String wrong = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"asha@example.com\",\"password\":\"wrongpass1\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();

        assertThat(JSON.readTree(unknown).get("message")).isEqualTo(JSON.readTree(wrong).get("message"));
    }

    @Test
    void adminRoleEndsUpInTheToken() throws Exception {
        signup("boss@example.com");
        UserEntity boss = userRepository.findByEmail("boss@example.com").orElseThrow();
        boss.getRoles().add(roleRepository.findByName("ADMIN").orElseThrow());
        userRepository.saveAndFlush(boss);

        String token = login("boss@example.com", "secret123");

        assertThat(jwtDecoder.decode(token).<List<String>>getClaim("roles")).containsExactly("ADMIN", "USER");
    }

    @Test
    void invalidEmailAndBlankNameAreRejected() throws Exception {
        mockMvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"name\":\"\",\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedEndpointsRejectAnonymousRequests() throws Exception {
        mockMvc.perform(post("/users/me")).andExpect(status().isUnauthorized());
    }
}
