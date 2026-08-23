package docuflow.service;

import docuflow.event.DocumentUploadedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class DocumentEventProducer {

    private final KafkaTemplate<String, DocumentUploadedEvent> kafkaTemplate;

    public DocumentEventProducer(KafkaTemplate<String, DocumentUploadedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, DocumentUploadedEvent>> publishDocumentUploaded(DocumentUploadedEvent event) {

        return kafkaTemplate.send("document.uploaded", event.documentId().toString(), event);
    }
}