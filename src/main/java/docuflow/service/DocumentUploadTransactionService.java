
package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentStatus;
import docuflow.entity.User;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class DocumentUploadTransactionService {

    private final DocumentRepository documentRepository;
    private final OutboxService outboxService;

    public DocumentUploadTransactionService(
            DocumentRepository documentRepository,
            OutboxService outboxService) {
        this.documentRepository = documentRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public Document saveDocumentAndCreateEvent(
            User user,
            String filename,
            String originalFilename,
            String contentType,
            long fileSize,
            String storageKey) {

        LocalDateTime now = LocalDateTime.now();

        Document document = new Document();
        document.setFilename(filename);
        document.setOriginalFilename(originalFilename);
        document.setContentType(contentType);
        document.setFileSize(fileSize);
        document.setStorageKey(storageKey);
        document.setStatus(DocumentStatus.UPLOADED);
        document.setCreatedAt(now);
        document.setUpdatedAt(now);
        document.setUser(user);

        Document saved = documentRepository.save(document);

        DocumentUploadedEvent event = new DocumentUploadedEvent(
                UUID.randomUUID(),
                saved.getId(),
                user.getId()
        );

        outboxService.createDocumentUploadedEvent(event);

        return saved;
    }
}
