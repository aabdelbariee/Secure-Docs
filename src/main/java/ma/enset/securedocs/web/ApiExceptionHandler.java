package ma.enset.securedocs.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiModels.ErrorView> status(ResponseStatusException exception) {
        String code = switch (exception.getStatusCode().value()) {
            case 401 -> "UNAUTHORIZED";
            case 403 -> "FORBIDDEN";
            case 404 -> "NOT_FOUND";
            case 409 -> "CONFLICT";
            default -> "REQUEST_ERROR";
        };
        return ResponseEntity.status(exception.getStatusCode())
                .body(ApiModels.ErrorView.of(code, exception.getReason() == null ? "Requête invalide" : exception.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiModels.ErrorView> validation(MethodArgumentNotValidException exception) {
        return ResponseEntity.badRequest().body(ApiModels.ErrorView.of("VALIDATION_ERROR", "Entrée invalide"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiModels.ErrorView> unreadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(ApiModels.ErrorView.of("BAD_REQUEST", "JSON invalide"));
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ApiModels.ErrorView> malformedMultipart(MultipartException exception) {
        return ResponseEntity.badRequest().body(ApiModels.ErrorView.of("BAD_REQUEST", "Corps de requête invalide"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiModels.ErrorView> unsupportedMediaType(HttpMediaTypeNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiModels.ErrorView.of("UNSUPPORTED_MEDIA_TYPE", "Type de contenu non pris en charge"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiModels.ErrorView> conflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiModels.ErrorView.of("CONFLICT", "Enregistrement en conflit"));
    }
}
