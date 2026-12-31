package local.securedocs;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "resources")
public class DocumentResource {
    @Id public String id;
    @Column(name = "owner_id", nullable = false) public String ownerId;
    @Column(nullable = false) public String title;
    @Column(nullable = false, columnDefinition = "LONGTEXT") public String content;
    @Column(name = "created_at", nullable = false) public Instant createdAt;
    @Column(name = "updated_at", nullable = false) public Instant updatedAt;
    protected DocumentResource() {}
    public DocumentResource(String id, String ownerId, String title, String content) {
        this.id = id; this.ownerId = ownerId; this.title = title; this.content = content;
        this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
}
