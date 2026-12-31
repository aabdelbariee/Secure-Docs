package local.securedocs;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id public String id;
    @Column(nullable = false, unique = true, length = 320) public String email;
    @Column(nullable = false, length = 32) public String role;
    @Column(nullable = false) public String password;
    @Column(name = "created_at", nullable = false) public Instant createdAt;
    protected UserAccount() {}
    public UserAccount(String id, String email, String role, String password) {
        this.id = id; this.email = email; this.role = role; this.password = password; this.createdAt = Instant.now();
    }
}
