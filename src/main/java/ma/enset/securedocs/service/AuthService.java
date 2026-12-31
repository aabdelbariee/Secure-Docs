package ma.enset.securedocs.service;

import ma.enset.securedocs.domain.AppUser;
import ma.enset.securedocs.domain.Role;
import ma.enset.securedocs.repository.AppUserRepository;
import ma.enset.securedocs.security.JwtTokenService;
import ma.enset.securedocs.security.LoginAttemptLimiter;
import ma.enset.securedocs.web.ApiModels;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    private final LoginAttemptLimiter attempts;
    private final String dummyPasswordHash;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokens,
                       LoginAttemptLimiter attempts) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.attempts = attempts;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public ApiModels.AuthResponse register(ApiModels.AuthRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email déjà enregistré");
        }
        AppUser user = users.save(new AppUser(email, passwordEncoder.encode(request.password()), Role.USER));
        return new ApiModels.AuthResponse(ApiModels.UserView.from(user), tokens.issue(user));
    }

    @Transactional(readOnly = true)
    public ApiModels.AuthResponse login(ApiModels.AuthRequest request, String clientAddress) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String key = (clientAddress == null ? "unknown" : clientAddress) + "|" + email;
        if (attempts.isBlocked(key)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Trop de tentatives. Réessayez dans une minute.");
        }
        AppUser user = users.findByEmailIgnoreCase(email).orElse(null);
        boolean validPassword = passwordEncoder.matches(request.password(),
                user == null ? dummyPasswordHash : user.getPasswordHash());
        if (user == null || !validPassword) {
            attempts.recordFailure(key);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }
        attempts.recordSuccess(key);
        return new ApiModels.AuthResponse(ApiModels.UserView.from(user), tokens.issue(user));
    }
}
