package parkgrid.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Verifies JWTs issued by parkgrid-auth. It only VERIFIES (signature + expiration);
 * tokens are created by parkgrid-auth using the same jwt.secret. No database access.
 */
@Component
public class JwtTokenValidator {

    private final SecretKey signingKey;

    public JwtTokenValidator(@Value("${jwt.secret}") String secret) {

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "jwt.secret (JWT_SECRET) must be at least 32 characters long");
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * @throws io.jsonwebtoken.JwtException     if the signature is wrong, the token is
     *                                          expired, malformed or unsupported
     * @throws IllegalArgumentException         if the token string is empty
     */
    public Claims validate(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
