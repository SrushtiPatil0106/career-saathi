package in.preptoplaced.security;

import java.security.Principal;
import java.util.Locale;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AccountService accounts;
    private final AuthThrottle throttle;

    AuthController(AccountService accounts, AuthThrottle throttle) {
        this.accounts = accounts;
        this.throttle = throttle;
    }

    public record Credentials(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {
        public Credentials {
            if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    public record PasswordConfirmation(@NotBlank @Size(min = 8, max = 72) String password) {}
    public record CurrentUser(String email) {}

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountService.Session register(@Valid @RequestBody Credentials body, HttpServletRequest request) {
        throttle.check(request.getRemoteAddr(), body.email());
        return accounts.register(body.email(), body.password());
    }

    @PostMapping("/auth/login")
    public AccountService.Session login(@Valid @RequestBody Credentials body, HttpServletRequest request) {
        throttle.check(request.getRemoteAddr(), body.email());
        return accounts.login(body.email(), body.password());
    }

    @GetMapping("/me")
    public CurrentUser me(Principal principal) {
        return new CurrentUser(accounts.email(UUID.fromString(principal.getName())));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt jwt) {
        accounts.logout(UUID.fromString(jwt.getSubject()), UUID.fromString(jwt.getClaimAsString("sid")));
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal principal, @Valid @RequestBody PasswordConfirmation body, HttpServletRequest request) {
        throttle.check(request.getRemoteAddr(), principal.getName());
        accounts.delete(UUID.fromString(principal.getName()), body.password());
    }
}
