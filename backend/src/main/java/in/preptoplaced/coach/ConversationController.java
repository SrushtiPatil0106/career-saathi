package in.preptoplaced.coach;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/coach/chat/sessions")
class ConversationController {
    private final JdbcTemplate db;
    private final PrivateText vault;

    ConversationController(JdbcTemplate db, PrivateText vault) {
        this.db = db;
        this.vault = vault;
    }

    record Name(@NotBlank @Size(max=60) @Pattern(regexp="[^\\p{Cc}]+") String title) {}
    record Conversation(UUID id, String title) {}

    // General is available to every student through the original /chat endpoints.
    @GetMapping
    List<Conversation> sessions(Principal principal) {
        UUID owner = UUID.fromString(principal.getName());
        return db.query("""
                SELECT id,encrypted_title FROM coach_session
                WHERE owner_id=? AND id<>owner_id ORDER BY created_at DESC,id DESC
                """, (rs, n) -> {
            UUID id = rs.getObject(1, UUID.class);
            return new Conversation(id, vault.open(owner + "/title/" + id, rs.getString(2), String.class));
        },owner);
    }

    @PostMapping
    @Transactional
    @ResponseStatus(CREATED)
    Conversation create(Principal principal, @Valid @RequestBody Name body) {
        UUID owner = UUID.fromString(principal.getName()), id = UUID.randomUUID();
        db.queryForObject("SELECT id FROM app_user WHERE id=? FOR UPDATE", UUID.class, owner);
        var existing = sessions(principal);
        String title = body.title().strip();
        if ("General".equalsIgnoreCase(title) || existing.stream().anyMatch(s -> s.title.equalsIgnoreCase(title)))
            throw new ResponseStatusException(CONFLICT, "Choose a different conversation name.");
        if (existing.size() >= 30)
            throw new ResponseStatusException(CONFLICT, "Delete a conversation before adding another. You can keep 30 named chats.");
        db.update("INSERT INTO coach_session(id,owner_id,encrypted_title) VALUES (?,?,?)",
                id,owner,vault.seal(owner + "/title/" + id,title));
        return new Conversation(id,title);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    void delete(Principal principal, @PathVariable UUID id) {
        int deleted = db.update("DELETE FROM coach_session WHERE owner_id=? AND id=? AND id<>owner_id",
                UUID.fromString(principal.getName()),id);
        if (deleted == 0) throw new ResponseStatusException(NOT_FOUND, "Conversation not found.");
    }
}
