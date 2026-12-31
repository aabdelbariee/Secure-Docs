package ma.enset.securedocs.service;

import ma.enset.securedocs.domain.AppUser;
import ma.enset.securedocs.domain.Document;
import ma.enset.securedocs.domain.Role;
import ma.enset.securedocs.repository.AppUserRepository;
import ma.enset.securedocs.repository.DocumentRepository;
import ma.enset.securedocs.web.ApiModels;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DocumentService {
    private final DocumentRepository documents;
    private final AppUserRepository users;

    public DocumentService(DocumentRepository documents, AppUserRepository users) {
        this.documents = documents;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ApiModels.DocumentView> list(String callerId, Role role) {
        List<Document> found = role == Role.ADMIN
                ? documents.findAll()
                : documents.findByOwner_IdOrderByCreatedAtDesc(callerId);
        return found.stream().map(ApiModels.DocumentView::from).toList();
    }

    @Transactional(readOnly = true)
    public ApiModels.DocumentView get(String id, String callerId, Role role) {
        Document document = role == Role.ADMIN
                ? documents.findById(id).orElseThrow(() -> notFound())
                : documents.findByIdAndOwner_Id(id, callerId).orElseThrow(() -> notFound());
        return ApiModels.DocumentView.from(document);
    }

    @Transactional
    public ApiModels.DocumentView create(String callerId, ApiModels.DocumentInput input) {
        AppUser owner = users.findById(callerId).orElseThrow(() -> unauthorized());
        Document created = documents.save(new Document(owner, input.title().trim(), input.content()));
        return ApiModels.DocumentView.from(created);
    }

    @Transactional
    public ApiModels.DocumentView update(String id, String callerId, Role role, ApiModels.DocumentInput input) {
        Document document = documents.findById(id).orElseThrow(() -> notFound());
        assertOwnerOrAdmin(document, callerId, role);
        document.update(input.title().trim(), input.content());
        return ApiModels.DocumentView.from(document);
    }

    @Transactional
    public void delete(String id, String callerId, Role role) {
        Document document = documents.findById(id).orElseThrow(() -> notFound());
        assertOwnerOrAdmin(document, callerId, role);
        documents.delete(document);
    }

    private void assertOwnerOrAdmin(Document document, String callerId, Role role) {
        if (role != Role.ADMIN && !document.getOwner().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ressource introuvable");
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentification requise");
    }
}
