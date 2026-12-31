package ma.enset.securedocs.web;

import jakarta.validation.Valid;
import ma.enset.securedocs.domain.Role;
import ma.enset.securedocs.service.DocumentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final DocumentService documents;

    public ResourceController(DocumentService documents) { this.documents = documents; }

    @GetMapping
    public Map<String, List<ApiModels.DocumentView>> list(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("resources", documents.list(jwt.getSubject(), role(jwt)));
    }

    @GetMapping("/{id}")
    public ApiModels.DocumentView get(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        return documents.get(id, jwt.getSubject(), role(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiModels.DocumentView create(@Valid @RequestBody ApiModels.DocumentInput input,
                                         @AuthenticationPrincipal Jwt jwt) {
        return documents.create(jwt.getSubject(), input);
    }

    @PutMapping("/{id}")
    public ApiModels.DocumentView update(@PathVariable String id,
                                         @Valid @RequestBody ApiModels.DocumentInput input,
                                         @AuthenticationPrincipal Jwt jwt) {
        return documents.update(id, jwt.getSubject(), role(jwt), input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        documents.delete(id, jwt.getSubject(), role(jwt));
    }

    private Role role(Jwt jwt) { return Role.valueOf(jwt.getClaimAsString("role")); }
}
