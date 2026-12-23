package in.preptoplaced.security;

import in.preptoplaced.entity.StudentAccount;
import in.preptoplaced.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AccountService {
    private static final Duration TOKEN_TTL = Duration.ofHours(2);
    private final JdbcClient db;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final String dummyHash;
    private final AccountRepository accounts;

    AccountService(JdbcClient db, PasswordEncoder passwords, JwtEncoder jwt, AccountRepository accounts) {
        this.accounts = accounts;
        this.db = db;
        this.passwords = passwords;
        this.jwt = jwt;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    record Session(String email, String token) {}


    @Transactional
    public Session register(String email, String password) {
        validatePassword(password);
        UUID id = UUID.randomUUID();
        try {
            db.sql("INSERT INTO app_user(id, email, password_hash) VALUES (?, ?, ?)")
                    .params(id, email, passwords.encode(password)).update();
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered.");
        }
        db.sql("INSERT INTO coach_session(id, owner_id) VALUES (?, ?)").params(id, id).update();
        return signIn(id, email);
    }

    @Transactional
    public Session login(String email, String password) {
        validatePassword(password);
        var account = accounts.findByEmail(email);
        // Do the expensive password check even when the email does not exist.
        if (!passwords.matches(password, account.map(StudentAccount::passwordHash).orElse(dummyHash)) || account.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect email or password.");
        }
        return signIn(account.get().id(), email);
    }

    private Session signIn(UUID id, String email) {
        UUID sid = UUID.randomUUID();
        Instant now = Instant.now();
        Instant expires = now.plus(TOKEN_TTL);
        db.sql("DELETE FROM auth_session WHERE user_id = ? AND expires_at <= CURRENT_TIMESTAMP")
                .param(id).update();
        db.sql("INSERT INTO auth_session(id, user_id, expires_at) VALUES (?, ?, ?)")
                .params(sid, id, expires.atOffset(ZoneOffset.UTC)).update();

        var claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER).audience(List.of(SecurityConfig.AUDIENCE))
                .subject(id.toString()).claim("sid", sid.toString())
                .issuedAt(now).expiresAt(expires).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Session(email, jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }

    String email(UUID id) {
        return accounts.findById(id).map(StudentAccount::email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again."));
    }

    void logout(UUID id, UUID sid) {
        db.sql("UPDATE auth_session SET revoked_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?")
                .params(sid, id).update();
    }

    @Transactional
    public void delete(UUID id, String password) {
        validatePassword(password);
        String hash = db.sql("SELECT password_hash FROM app_user WHERE id = ? FOR UPDATE").param(id)
                .query(String.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again."));
        if (!passwords.matches(password, hash)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Incorrect password.");
        }
        // All private data belongs to this account through cascading foreign keys.
        db.sql("DELETE FROM app_user WHERE id = ?").param(id).update();
    }

    private static void validatePassword(String password) {
        // BCrypt works in bytes. Never silently truncate a multibyte password.
        if (password.codePointCount(0, password.length()) < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72 || password.indexOf('\0') >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use at least 8 characters and at most 72 UTF-8 bytes for your password.");
        }
    }
}
