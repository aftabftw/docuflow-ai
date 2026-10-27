
package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentStatus;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.DocumentRepository;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class DocumentEventConsumer {

    private final DocumentProcessingService documentProcessingService;
    private final DocumentRepository documentRepository;

    public DocumentEventConsumer(
            DocumentProcessingService documentProcessingService,
            DocumentRepository documentRepository) {
        this.documentProcessingService = documentProcessingService;
        this.documentRepository = documentRepository;
    }

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(
                    delay = 2000,
                    multiplier = 2.0,
                    maxDelay = 10000
            )
    )
    @KafkaListener(
            topics = "document.uploaded",
            groupId = "document-processing-group"
    )
    public void consume(DocumentUploadedEvent event) {
        System.out.println("Received document.uploaded event: " + event);
        documentProcessingService.process(event);
    }

    @DltHandler
    @Transactional
    public void handleDlt(DocumentUploadedEvent event) {
        Document document = documentRepository
                .findByIdForUpdate(event.documentId())
                .orElse(null);

        if (document == null) {
            System.err.println(
                    "DLT event references missing document: "
                            + event.documentId()
            );
            return;
        }

        document.setStatus(DocumentStatus.FAILED);
        document.setUpdatedAt(LocalDateTime.now());
        document.setFailureReason(
                "Processing exhausted Kafka retries. Check application logs."
        );

        documentRepository.save(document);

        System.err.println(
                "Document marked FAILED after retries: "
                        + event.documentId()
        );
    }
}
