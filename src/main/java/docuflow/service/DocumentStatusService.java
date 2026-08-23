package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentStatus;
import docuflow.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentStatusService {

    private final DocumentRepository documentRepository;

    public DocumentStatusService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Transactional(readOnly = true)
    public boolean isProcessed(Long documentId) {

        Document document = documentRepository.findById(documentId) .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        return document.getStatus() == DocumentStatus.PROCESSED;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessing(Long documentId) {
        Document document = documentRepository.findById(documentId).orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        document.setStatus(DocumentStatus.PROCESSING);
        documentRepository.save(document);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessed(Long documentId) {

        Document document = documentRepository.findById(documentId).orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        document.setStatus(DocumentStatus.PROCESSED);
        documentRepository.save(document);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long documentId) {

        Document document = documentRepository.findById(documentId).orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        document.setStatus(DocumentStatus.FAILED);
        documentRepository.save(document);
    }
}