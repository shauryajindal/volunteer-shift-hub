package edu.project.volunteer;

import static edu.project.volunteer.ApiModels.*;

import edu.project.volunteer.model.Account;
import edu.project.volunteer.repository.AccountRepository;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final Clock clock;
    private final String dummyHash;

    AuthController(AccountRepository accounts, PasswordEncoder passwords, JwtEncoder encoder, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
        this.clock = clock;
        this.dummyHash = passwords.encode("unused-login");
    }

    @PostMapping("/login")
    Token login(@Valid @RequestBody Login input) {
        Account account = accounts.findByUsername(input.username().strip()).orElse(null);
        String hash = account == null ? dummyHash : account.getPasswordHash();
        if (!passwords.matches(input.password(), hash) || account == null) {
            throw new ApiErrors.Problem(HttpStatus.UNAUTHORIZED, "invalid_login", "Check your username and password.");
        }
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(account.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_LIFETIME))
                .claim("roles", List.of(account.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Token(token, "Bearer", TOKEN_LIFETIME.toSeconds(), account.getRole());
    }
}
