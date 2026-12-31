package ma.enset.securedocs.web;

import ma.enset.securedocs.SecureDocsApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {
    @GetMapping("/health")
    public Map<String, String> health() {
        String version = SecureDocsApplication.class.getPackage().getImplementationVersion();
        return Map.of("status", "ok", "version", version == null ? "2.0.0" : version, "runtime", "Java " + Runtime.version().feature());
    }
}
