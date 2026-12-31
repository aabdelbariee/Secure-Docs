package ma.enset.securedocs.web;

import ma.enset.securedocs.repository.AppUserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AppUserRepository users;

    public AdminController(AppUserRepository users) { this.users = users; }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, List<ApiModels.UserView>> users() {
        return Map.of("users", users.findAll().stream().map(ApiModels.UserView::from).toList());
    }
}
