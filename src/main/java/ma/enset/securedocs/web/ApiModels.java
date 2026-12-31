package ma.enset.securedocs.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ma.enset.securedocs.web.validation.CodePointLength;
import ma.enset.securedocs.web.validation.StrictJsonStringDeserializer;
import ma.enset.securedocs.domain.AppUser;
import ma.enset.securedocs.domain.Document;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.Instant;

public final class ApiModels {
    private ApiModels() {}

    public record AuthRequest(
            @JsonDeserialize(using = StrictJsonStringDeserializer.class) @NotBlank @Email @Size(max = 254) String email,
            @JsonDeserialize(using = StrictJsonStringDeserializer.class) @NotBlank @CodePointLength(min = 12, max = 128) String password) {}

    public record UserView(String id, String email, String role, Instant createdAt) {
        public static UserView from(AppUser user) {
            return new UserView(user.getId(), user.getEmail(), user.getRole().name(), user.getCreatedAt());
        }
    }

    public record AuthResponse(UserView user, String token) {}

    public record DocumentInput(
            @JsonDeserialize(using = StrictJsonStringDeserializer.class) @NotBlank @CodePointLength(max = 120) @Pattern(regexp = "^[^<>]*$") String title,
            @JsonDeserialize(using = StrictJsonStringDeserializer.class) @NotBlank @CodePointLength(max = 10000) @Pattern(regexp = "^[^<>]*$") String content) {}

    public record DocumentView(String id, String ownerId, String title, String content,
                               Instant createdAt, Instant updatedAt) {
        public static DocumentView from(Document document) {
            return new DocumentView(document.getId(), document.getOwner().getId(), document.getTitle(),
                    document.getContent(), document.getCreatedAt(), document.getUpdatedAt());
        }
    }

    public record ErrorView(ErrorDetail error) {
        public static ErrorView of(String code, String message) {
            return new ErrorView(new ErrorDetail(code, message));
        }
    }

    public record ErrorDetail(String code, String message) {}
}
