package in.preptoplaced.entity;

import java.util.UUID;
import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

/** Read model only. Credentials are written in the same transaction as session creation. */
@Entity
@Immutable
@Table(name = "app_user")
public class StudentAccount {
    @Id private UUID id;
    @Column(nullable = false, length = 254) private String email;
    @Column(name = "password_hash", nullable = false, length = 60) private String passwordHash;
    protected StudentAccount() {}
    public UUID id() { return id; }
    public String email() { return email; }
    public String passwordHash() { return passwordHash; }
}
