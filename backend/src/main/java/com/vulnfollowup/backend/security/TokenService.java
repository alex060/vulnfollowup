package com.vulnfollowup.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

@Service
public class TokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final String JWT_HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final ObjectMapper objectMapper;
    private final byte[] secretKey;
    private final long expirationSeconds;

    public TokenService(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-seconds:28800}") long expirationSeconds) {
        this.objectMapper = objectMapper;
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
    }

    public record TokenClaims(String username, String role, long expiresAt) {
    }

    public String generateToken(String username, String role) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expirationSeconds;

        Map<String, Object> payload = Map.of(
                "sub", username,
                "role", role,
                "iat", now,
                "exp", exp
        );
        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8));

        String data = JWT_HEADER_B64 + "." + payloadB64;
        String signature = sign(data);
        return data + "." + signature;
    }

    public Optional<TokenClaims> validateToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }

        String data = parts[0] + "." + parts[1];
        String expectedSig = sign(data);

        // Comparacion en tiempo constante para evitar ataques de temporizacion
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }

        try {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(decoded, new TypeReference<>() {});
            String sub = (String) claims.get("sub");
            String role = (String) claims.get("role");
            Number expNum = (Number) claims.get("exp");

            if (sub == null || role == null || expNum == null) {
                return Optional.empty();
            }
            long exp = expNum.longValue();
            if (Instant.now().getEpochSecond() >= exp) {
                return Optional.empty();
            }
            return Optional.of(new TokenClaims(sub, role, exp));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secretKey, HMAC_ALG));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo firmar el token JWT", ex);
        }
    }
}
