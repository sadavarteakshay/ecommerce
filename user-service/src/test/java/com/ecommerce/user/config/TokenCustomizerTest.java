package com.ecommerce.user.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

class TokenCustomizerTest {

    private final OAuth2TokenCustomizer<JwtEncodingContext> customizer =
            new AuthorizationServerConfig().tokenCustomizer();

    private JwtClaimsSet.Builder customize(OAuth2TokenType type, AuthorizationGrantType grant,
                                           UsernamePasswordAuthenticationToken principal) {
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder();
        JwtEncodingContext context = JwtEncodingContext
                .with(JwsHeader.with(SignatureAlgorithm.RS256), claims)
                .tokenType(type)
                .authorizationGrantType(grant)
                .principal(principal)
                .build();
        customizer.customize(context);
        return claims;
    }

    @Test
    void userAccessTokenGetsRolesWithoutPrefix() {
        var principal = UsernamePasswordAuthenticationToken.authenticated("asha", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN")));

        JwtClaimsSet claims = customize(OAuth2TokenType.ACCESS_TOKEN, AuthorizationGrantType.AUTHORIZATION_CODE,
                principal).issuer("i").build();

        assertThat(claims.<List<String>>getClaim("roles")).containsExactly("ADMIN", "USER");
    }

    @Test
    void refreshTokensAreLeftAlone() {
        var principal = UsernamePasswordAuthenticationToken.authenticated("asha", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        JwtClaimsSet claims = customize(new OAuth2TokenType("id_token"), AuthorizationGrantType.AUTHORIZATION_CODE,
                principal).issuer("i").build();

        assertThat(claims.getClaims()).doesNotContainKey("roles");
    }
}
