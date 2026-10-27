
package docuflow.service;

import docuflow.dto.DocumentResponse;
import docuflow.entity.Document;
import docuflow.entity.User;
import docuflow.repository.DocumentRepository;
import docuflow.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentUploadTransactionService uploadTransactionService;
    private final StorageService storageService;

    public DocumentService(
            DocumentRepository documentRepository,
            UserRepository userRepository,
            DocumentUploadTransactionService uploadTransactionService,
            StorageService storageService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.uploadTransactionService = uploadTransactionService;
        this.storageService = storageService;
    }

    @CacheEvict(value = "userDocuments", key = "#userDetails.username")
    public DocumentResponse upload(
            MultipartFile file,
            UserDetails userDetails) throws IOException {

        if (file.isEmpty()) {
            throw new RuntimeException("File cannot be empty");
        }

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String originalFilename = file.getOriginalFilename();
        String filename = System.currentTimeMillis() + "_" + originalFilename;

        String storageKey = "documents/" + user.getId()
                + "/" + UUID.randomUUID() + "/" + filename;

        try {
            storageService.upload(storageKey, file);

            Document saved =
                    uploadTransactionService.saveDocumentAndCreateEvent(
                            user,
                            filename,
                            originalFilename,
                            file.getContentType(),
                            file.getSize(),
                            storageKey
                    );

            return toResponse(saved);

        } catch (Exception e) {
            try {
                storageService.delete(storageKey);
            } catch (Exception cleanupException) {
                System.err.println(
                        "Failed to clean up S3 object: " + storageKey
                );
                e.addSuppressed(cleanupException);
            }

            throw e;
        }
    }

    @Transactional
    @Cacheable(value = "userDocuments", key = "#userDetails.username")
    public List<DocumentResponse> getMyDocuments(UserDetails userDetails) {

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return documentRepository.findByUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private DocumentResponse toResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getFilename(),
                document.getOriginalFilename(),
                document.getContentType(),
                document.getFileSize(),
                document.getStatus(),
                document.getCreatedAt()
        );
    }
}
