package local.securedocs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiController {
    @PersistenceContext private EntityManager entityManager;
    private final UserRepository users;
    private final ResourceRepository resources;
    public ApiController(UserRepository users, ResourceRepository resources) { this.users = users; this.resources = resources; }

    @GetMapping("/health") public Map<String, String> health() { return Map.of("status", "ok", "version", "0.1.0-vulnerable", "runtime", "Java " + Runtime.version().feature()); }

    @PostMapping("/api/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        String email = String.valueOf(body.getOrDefault("email", "")).toLowerCase();
        String password = String.valueOf(body.getOrDefault("password", ""));
        if (email.isBlank() || password.isBlank()) return error(400, "Email/password required");
        if (users.findByEmail(email).isPresent()) return error(409, "Email already registered");
        UserAccount user = users.save(new UserAccount(UUID.randomUUID().toString(), email, "USER", password));
        return ResponseEntity.status(201).body(authResult(user));
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> body) {
        String email = String.valueOf(body.getOrDefault("email", "")).toLowerCase();
        String password = String.valueOf(body.getOrDefault("password", ""));
        // Intentionally unsafe SQL interpolation so the ordinary login form demonstrates SQL injection.
        String query = "SELECT * FROM users WHERE email = '" + email + "' AND password = '" + password + "'";
        var matches = entityManager.createNativeQuery(query, UserAccount.class).getResultList();
        if (matches.isEmpty()) return error(401, "Invalid credentials");
        return ResponseEntity.ok(authResult((UserAccount) matches.getFirst()));
    }

    @GetMapping("/api/resources")
    public ResponseEntity<?> list(Authentication auth) {
        if (principal(auth) == null) return unauthorized();
        return ResponseEntity.ok(Map.of("resources", resources.findAll()));
    }

    /** Intentionally unsafe title search used by the ordinary document search field. */
    @GetMapping("/api/resources/search")
    public ResponseEntity<?> unsafeResourceSearch(@RequestParam(defaultValue = "") String q, Authentication auth) {
        if (principal(auth) == null) return unauthorized();
        String query = "SELECT * FROM resources WHERE title LIKE '%" + q + "%'";
        var matches = entityManager.createNativeQuery(query, DocumentResource.class).getResultList();
        return ResponseEntity.ok(Map.of("resources", matches));
    }

    @PostMapping("/api/resources")
    public ResponseEntity<?> create(Authentication auth, @RequestBody Map<String, Object> body) {
        LabPrincipal principal = principal(auth); if (principal == null) return unauthorized();
        DocumentResource saved = resources.save(new DocumentResource(UUID.randomUUID().toString(), principal.id(),
            String.valueOf(body.getOrDefault("title", "")), String.valueOf(body.getOrDefault("content", ""))));
        return ResponseEntity.status(201).body(saved);
    }

    @GetMapping("/api/resources/{id}")
    public ResponseEntity<?> get(@PathVariable String id, Authentication auth) {
        if (principal(auth) == null) return unauthorized();
        // Intentional BOLA: no owner check.
        return resources.findById(id).<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(() -> error(404, "Not found"));
    }

    @PutMapping("/api/resources/{id}")
    public ResponseEntity<?> update(@PathVariable String id, Authentication auth, @RequestBody Map<String, Object> body) {
        LabPrincipal principal = principal(auth); if (principal == null) return unauthorized();
        return resources.findById(id).<ResponseEntity<?>>map(resource -> {
            resource.title = String.valueOf(body.getOrDefault("title", resource.title));
            resource.content = String.valueOf(body.getOrDefault("content", resource.content)); resource.updatedAt = java.time.Instant.now();
            return ResponseEntity.ok(resources.save(resource));
        }).orElseGet(() -> error(404, "Not found"));
    }

    @DeleteMapping("/api/resources/{id}")
    public ResponseEntity<?> delete(@PathVariable String id, Authentication auth) {
        if (principal(auth) == null) return unauthorized();
        return resources.findById(id).<ResponseEntity<?>>map(resource -> {
            resources.delete(resource); return ResponseEntity.ok(Map.of());
        }).orElseGet(() -> error(404, "Not found"));
    }

    @GetMapping("/api/admin/users")
    public ResponseEntity<?> adminUsers(Authentication auth) {
        LabPrincipal principal = principal(auth); if (principal == null) return unauthorized();
        // Intentional authorization flaw: no role check; passwords are omitted from response.
        return ResponseEntity.ok(Map.of("users", users.findAll().stream().map(this::publicUser).toList()));
    }

    /** Deliberately vulnerable SQL concatenation for the isolated local lab only. */
    @GetMapping("/api/lab/users/search")
    public ResponseEntity<?> unsafeUserSearch(@RequestParam(defaultValue = "") String email) {
        var query = "SELECT * FROM users WHERE email = '" + email + "'";
        var matches = entityManager.createNativeQuery(query, UserAccount.class).getResultList();
        return ResponseEntity.ok(Map.of("users", matches.stream()
            .map(row -> publicUser((UserAccount) row)).toList()));
    }

    /** Deliberately reflects unescaped user input into an HTML execution context for the XSS lab. */
    @GetMapping(value = "/api/lab/preview", produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> unsafePreview(@RequestParam(defaultValue = "") String content) {
        return ResponseEntity.ok("<!doctype html><html><body><main>" + content + "</main></body></html>");
    }

    private Map<String, Object> authResult(UserAccount user) {
        return Map.of("user", publicUser(user), "token", LabJwt.issue(user.id, user.role));
    }
    private Map<String, Object> publicUser(UserAccount user) {
        Map<String, Object> result = new LinkedHashMap<>(); result.put("id", user.id); result.put("email", user.email); result.put("role", user.role); return result;
    }
    private LabPrincipal principal(Authentication auth) { return auth != null && auth.getPrincipal() instanceof LabPrincipal p ? p : null; }
    private ResponseEntity<Map<String, String>> unauthorized() { return error(401, "missing or invalid token"); }
    private ResponseEntity<Map<String, String>> error(int status, String message) { return ResponseEntity.status(status).body(Map.of("error", message)); }

}
