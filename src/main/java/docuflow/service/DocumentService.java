package docuflow.service;

import docuflow.dto.DocumentResponse;
import docuflow.entity.Document;
import docuflow.entity.DocumentStatus;
import docuflow.entity.User;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.DocumentRepository;
import docuflow.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final OutboxService outboxService;

    private final Path uploadDirectory = Paths.get("uploads");

    public DocumentService(DocumentRepository documentRepository, UserRepository userRepository, OutboxService outboxService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.outboxService = outboxService;
    }

    @CacheEvict(value = "userDocuments", key = "#userDetails.username")
    public DocumentResponse upload(MultipartFile file, UserDetails userDetails) throws IOException {
        if (file.isEmpty()) {
            throw new RuntimeException("File cannot be empty");
        }
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow(() -> new RuntimeException("User not found"));

        Files.createDirectories(uploadDirectory);

        String filename = System.currentTimeMillis() + "_" + file.getOriginalFilename();

        Path destination = uploadDirectory.resolve(filename);

        Files.copy(file.getInputStream(), destination);

        Document document = new Document();

        document.setFilename(filename);
        document.setOriginalFilename(file.getOriginalFilename());
        document.setContentType(file.getContentType());
        document.setFileSize(file.getSize());
        document.setStoragePath(destination.toString());
        document.setStatus(DocumentStatus.UPLOADED);
        document.setCreatedAt(LocalDateTime.now());
        document.setUpdatedAt(LocalDateTime.now());
        document.setUser(user);

        Document saved = documentRepository.save(document);
        DocumentUploadedEvent event = new DocumentUploadedEvent(saved.getId(), user.getId());
        outboxService.createDocumentUploadedEvent(event);

        return toResponse(saved);
    }
    @Transactional
    @Cacheable(value = "userDocuments", key = "#userDetails.username")
    public List<DocumentResponse> getMyDocuments(UserDetails userDetails) {

        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow(() -> new RuntimeException("User not found"));

        return documentRepository
                .findByUserId(user.getId())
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
                document.getCreatedAt());
    }
}