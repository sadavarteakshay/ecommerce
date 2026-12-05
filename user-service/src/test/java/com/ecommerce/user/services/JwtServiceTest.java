package com.ecommerce.user.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.user.config.JwtConfig;
import com.ecommerce.user.entities.RoleEntity;
import com.ecommerce.user.entities.UserEntity;
import com.ecommerce.user.exceptions.InvalidTokenException;
import com.nimbusds.jose.jwk.RSAKey;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

class JwtServiceTest {

    private JwtService jwtService;
    private UserEntity user;

    @BeforeEach
    void setUp() throws Exception {
        JwtConfig config = new JwtConfig();
        RSAKey key = config.rsaKey();
        JwtEncoder encoder = config.jwtEncoder(config.jwkSource(key));
        JwtDecoder decoder = config.jwtDecoder(key);
        jwtService = new JwtService(encoder, decoder, "http://issuer");

        user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setEmail("asha@example.com");
        user.getRoles().add(new RoleEntity("USER"));
        user.getRoles().add(new RoleEntity("ADMIN"));
    }

    @Test
    void issuedTokenCarriesUserClaims() {
        String token = jwtService.issue(user, "jti-1", Instant.now(), Instant.now().plusSeconds(60));

        Jwt jwt = jwtService.parse(token);

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getId()).isEqualTo("jti-1");
        assertThat(jwt.<String>getClaim("email")).isEqualTo("asha@example.com");
        assertThat(jwt.<java.util.List<String>>getClaim("roles")).containsExactly("ADMIN", "USER");
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwtService.issue(user, "jti-2", Instant.now().minusSeconds(600), Instant.now().minusSeconds(300));

        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.issue(user, "jti-3", Instant.now(), Instant.now().plusSeconds(60));
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThatThrownBy(() -> jwtService.parse(tampered)).isInstanceOf(InvalidTokenException.class);
    }
}
