package com.udev.hotel.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;
import com.udev.hotel.domain.entity.User;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private static final String ISSUER = "hostelo";
    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final long lifetime;

    public JwtService(@Value("${security.jwt.secret-key}") String secret,
                      @Value("${security.jwt.expiration-time}") long lifetime) {
        byte[] key = Base64.getDecoder().decode(secret);
        if (key.length < 32 || lifetime <= 0) throw new IllegalArgumentException("Invalid JWT configuration");
        this.lifetime = lifetime;
        this.algorithm = Algorithm.HMAC256(key);
        this.verifier = JWT.require(algorithm).withIssuer(ISSUER)
                .withClaimPresence("exp").withClaimPresence("sub").withClaimPresence("uid").build();
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        return JWT.create().withIssuer(ISSUER).withSubject(user.getId().toString())
                .withClaim("uid", user.getId()).withClaim("version", user.getCredentialVersion())
                .withIssuedAt(now).withExpiresAt(now.plusMillis(lifetime)).sign(algorithm);
    }

    public long getExpirationTime() {
        return lifetime;
    }

    public DecodedJWT verify(String token) {
        if (token.length() > 4096) throw new IllegalArgumentException("Invalid token");
        var claims = verifier.verify(token);
        if (claims.getSubject() == null || claims.getExpiresAt() == null)
            throw new IllegalArgumentException("Incomplete token");
        return claims;
    }

    public boolean matches(DecodedJWT claims, User user) {
        return user.getId().equals(claims.getClaim("uid").asLong())
                && Objects.equals(user.getCredentialVersion(), claims.getClaim("version").asString())
                && user.getId().toString().equals(claims.getSubject());
    }
}
