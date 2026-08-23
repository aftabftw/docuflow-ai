package docuflow.service;

import docuflow.event.DocumentUploadedEvent;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.stereotype.Service;

@Service
public class DocumentEventConsumer {

    private final DocumentProcessingService documentProcessingService;

    public DocumentEventConsumer(DocumentProcessingService documentProcessingService) {
        this.documentProcessingService = documentProcessingService;
    }

    @RetryableTopic(attempts = "4", backOff = @BackOff(delay = 2000, multiplier = 2.0, maxDelay = 10000))
    @KafkaListener(topics = "document.uploaded", groupId = "document-processing-group")
    public void consume(DocumentUploadedEvent event) {

        System.out.println("========== KAFKA EVENT ==========");
        System.out.println("Received document.uploaded event: " + event);

        documentProcessingService.process(event.documentId());
    }

    @DltHandler
    public void handleDlt(DocumentUploadedEvent event) {

        System.out.println("========== DLT MESSAGE ==========");
        System.out.println("Document permanently failed: " + event);

        // Later we can update DB status / create failure record here.
    }
}