package docuflow.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import docuflow.entity.OutboxEvent;
import docuflow.entity.OutboxStatus;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    public void createDocumentUploadedEvent(DocumentUploadedEvent event) {

        try {

            OutboxEvent outboxEvent = new OutboxEvent();

            outboxEvent.setAggregateType("DOCUMENT");
            outboxEvent.setAggregateId(event.documentId());
            outboxEvent.setEventType("DOCUMENT_UPLOADED");

            outboxEvent.setPayload(objectMapper.writeValueAsString(event));

            outboxEvent.setStatus(OutboxStatus.PENDING);
            outboxEvent.setCreatedAt(LocalDateTime.now());
            outboxEvent.setRetryCount(0);

            outboxEventRepository.save(outboxEvent);

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize document event", e);
        }
    }
}