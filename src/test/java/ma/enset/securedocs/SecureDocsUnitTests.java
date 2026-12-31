package ma.enset.securedocs;

import jakarta.validation.Validation;
import tools.jackson.databind.ObjectMapper;
import ma.enset.securedocs.domain.Role;
import ma.enset.securedocs.security.LoginAttemptLimiter;
import ma.enset.securedocs.web.ApiModels;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecureDocsUnitTests {
    @Test
    void requestTextFieldsRejectNonStringJsonValues() {
        var mapper = new ObjectMapper();
        assertThrows(Exception.class, () -> mapper.readValue(
                "{\"title\":\"note\",\"content\":false}", ApiModels.DocumentInput.class));
        assertThrows(Exception.class, () -> mapper.readValue(
                "{\"email\":\"user@example.test\",\"password\":12345}", ApiModels.AuthRequest.class));
    }

    @Test
    void rolesAreExplicitlyNamedForJwtAuthorityMapping() {
        assertEquals("USER", Role.USER.name());
        assertEquals("ADMIN", Role.ADMIN.name());
    }

    @Test
    void passwordLengthUsesUnicodeCodePointsAsOpenApiDoes() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var elevenCodePoints = new ApiModels.AuthRequest("unicode@example.test", "😀".repeat(11));
            var twelveCodePoints = new ApiModels.AuthRequest("unicode@example.test", "😀".repeat(12));
            assertFalse(validator.validate(elevenCodePoints).isEmpty());
            assertTrue(validator.validate(twelveCodePoints).isEmpty());
        }
    }

    @Test
    void documentMaximumCountsUnicodeCodePoints() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var overLimit = new ApiModels.DocumentInput("😀".repeat(121), "body");
            assertFalse(validator.validate(overLimit).isEmpty());
        }
    }

    @Test
    void loginAttemptLimiterBlocksSixthFailureAndCanResetOnSuccess() {
        var limiter = new LoginAttemptLimiter();
        for (int i = 0; i < 5; i++) {
            assertFalse(limiter.isBlocked("127.0.0.1|user@example.test"));
            limiter.recordFailure("127.0.0.1|user@example.test");
        }
        assertTrue(limiter.isBlocked("127.0.0.1|user@example.test"));
        limiter.recordSuccess("127.0.0.1|user@example.test");
        assertFalse(limiter.isBlocked("127.0.0.1|user@example.test"));
    }

    @Test
    void loginAttemptLimiterBoundsTrackedIdentities() {
        var limiter = new LoginAttemptLimiter(Clock.systemUTC(), 2);
        for (int i = 0; i < 5; i++) limiter.recordFailure("first@example.test");
        assertTrue(limiter.isBlocked("first@example.test"));

        limiter.recordFailure("second@example.test");
        limiter.recordFailure("third@example.test");

        assertFalse(limiter.isBlocked("first@example.test"));
        assertTrue(limiter.isBlocked("second@example.test") == false);
        assertTrue(limiter.isBlocked("third@example.test") == false);
    }
}
