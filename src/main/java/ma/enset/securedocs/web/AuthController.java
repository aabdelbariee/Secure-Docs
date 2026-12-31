package ma.enset.securedocs.web;

import jakarta.validation.Valid;
import ma.enset.securedocs.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiModels.AuthResponse register(@Valid @RequestBody ApiModels.AuthRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public ApiModels.AuthResponse login(@Valid @RequestBody ApiModels.AuthRequest request,
                                        HttpServletRequest servletRequest) {
        return auth.login(request, servletRequest.getRemoteAddr());
    }
}
