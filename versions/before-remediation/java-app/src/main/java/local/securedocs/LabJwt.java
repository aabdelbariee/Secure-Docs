package local.securedocs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Compact HS256 JWTs for the deliberately vulnerable teaching variant.
 * The hard-coded, low-entropy key and the missing expiration check are intentional flaws.
 */
final class LabJwt {
    static final String WEAK_LAB_SECRET = java.util.UUID.randomUUID().toString();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private LabJwt() {}

    static String issue(String subject, String role) {
        try {
            String header = encode(MAPPER.writeValueAsBytes(Map.of("typ", "JWT", "alg", "HS256")));
            String payload = encode(MAPPER.writeValueAsBytes(Map.of(
                "iss", "secure-docs-lab",
                "sub", subject,
                "role", role,
                "iat", System.currentTimeMillis() / 1000
            )));
            String signingInput = header + "." + payload;
            return signingInput + "." + encode(sign(signingInput));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to issue lab JWT", exception);
        }
    }

    static JsonNode verify(String token, ObjectMapper mapper) throws Exception {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) throw new IllegalArgumentException("Malformed compact JWT");
        JsonNode header = mapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
        if (!"JWT".equals(header.path("typ").asText()) || !"HS256".equals(header.path("alg").asText())) {
            throw new IllegalArgumentException("Unsupported JWT header");
        }
        String signingInput = parts[0] + "." + parts[1];
        byte[] supplied = Base64.getUrlDecoder().decode(parts[2]);
        if (!MessageDigest.isEqual(sign(signingInput), supplied)) {
            throw new IllegalArgumentException("Invalid JWT signature");
        }
        // Deliberate flaw: the lab token has no exp claim and this verifier checks no expiry.
        return mapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
    }

    private static byte[] sign(String signingInput) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEAK_LAB_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII));
    }

    private static String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }
}
