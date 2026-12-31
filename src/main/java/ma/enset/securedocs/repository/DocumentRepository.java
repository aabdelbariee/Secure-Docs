package ma.enset.securedocs.repository;

import ma.enset.securedocs.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, String> {
    List<Document> findByOwner_IdOrderByCreatedAtDesc(String ownerId);
    Optional<Document> findByIdAndOwner_Id(String id, String ownerId);
}
