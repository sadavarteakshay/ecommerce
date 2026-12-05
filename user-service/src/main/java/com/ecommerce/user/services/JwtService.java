package com.ecommerce.user.services;

import com.ecommerce.user.entities.RoleEntity;
import com.ecommerce.user.entities.UserEntity;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import com.ecommerce.user.exceptions.InvalidTokenException;

/** Creates and checks signed (RS256) JWTs. Whether the session is still active is checked elsewhere. */
@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final String issuer;

    public JwtService(JwtEncoder encoder, JwtDecoder decoder, @Value("${auth.issuer}") String issuer) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.issuer = issuer;
    }

    public String issue(UserEntity user, String tokenId, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .id(tokenId)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("email", user.getEmail())
                .claim("roles", user.getRoles().stream().map(RoleEntity::getName).sorted().toList())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** Verifies signature and expiry. */
    public Jwt parse(String token) {
        try {
            return decoder.decode(token);
        } catch (JwtException e) {
            throw new InvalidTokenException("Token is invalid or expired");
        }
    }
}
