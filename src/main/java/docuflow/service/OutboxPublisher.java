package docuflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import docuflow.entity.OutboxEvent;
import docuflow.entity.OutboxStatus;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.OutboxEventRepository;
import java.util.concurrent.ExecutionException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final DocumentEventProducer documentEventProducer;
    private final ObjectMapper objectMapper;

    public OutboxPublisher(OutboxEventRepository outboxEventRepository, DocumentEventProducer documentEventProducer, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.documentEventProducer = documentEventProducer;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {

        List<OutboxEvent> events = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

        for (OutboxEvent event : events) {
            try {
                publish(event);

            } catch (Exception e) {
                event.setRetryCount(event.getRetryCount() + 1);

                outboxEventRepository.save(event);

                System.err.println("Failed to publish outbox event " + event.getId());
            }
        }
    }

    private void publish(OutboxEvent outboxEvent) throws Exception {

        if (!"DOCUMENT_UPLOADED".equals(outboxEvent.getEventType())) {
            return;
        }

        DocumentUploadedEvent event = objectMapper.readValue(outboxEvent.getPayload(), DocumentUploadedEvent.class);

        documentEventProducer.publishDocumentUploaded(event).get();

        outboxEvent.setStatus(OutboxStatus.PUBLISHED);

        outboxEvent.setPublishedAt(LocalDateTime.now());

        outboxEventRepository.save(outboxEvent);
    }
}