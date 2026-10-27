package docuflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import docuflow.entity.OutboxEvent;
import docuflow.entity.OutboxStatus;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.OutboxEventRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OutboxPublisher {
    private static final int MAX_RETRIES = 10;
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

        recoverStaleEvents();

        List<OutboxEvent> events = outboxEventRepository.findReadyEvents(OutboxStatus.PENDING, LocalDateTime.now(), org.springframework.data.domain.PageRequest.of(0, 50));

        for (OutboxEvent event : events) {
            try {
                int claimed = outboxEventRepository.claimEvent(event.getId(), OutboxStatus.PENDING, OutboxStatus.PUBLISHING, LocalDateTime.now());

                if (claimed == 0) {
                    continue;
                }

                publish(event);

            } catch (Exception e) {
                int retryCount = event.getRetryCount() + 1;

                event.setRetryCount(retryCount);
                event.setClaimedAt(null);

                if (retryCount >= MAX_RETRIES) {
                    event.setStatus(OutboxStatus.FAILED);
                    event.setNextRetryAt(null);

                    System.err.println(
                            "Outbox event permanently failed after "
                                    + retryCount + " attempts: " + event.getId()
                    );
                } else {
                    event.setStatus(OutboxStatus.PENDING);
                    event.setNextRetryAt(calculateNextRetry(retryCount));

                    System.err.println(
                            "Outbox event retry " + retryCount
                                    + " scheduled: " + event.getId()
                    );
                }

                outboxEventRepository.save(event);
            }
        }
    }

    private void publish(OutboxEvent outboxEvent) throws Exception {

        if (!"DOCUMENT_UPLOADED".equals(outboxEvent.getEventType())) {
            throw new IllegalArgumentException(
                    "Unsupported outbox event type: " + outboxEvent.getEventType()
            );
        }

        DocumentUploadedEvent event = objectMapper.readValue(outboxEvent.getPayload(), DocumentUploadedEvent.class);

        documentEventProducer.publishDocumentUploaded(event).get();

        outboxEvent.setStatus(OutboxStatus.PUBLISHED);

        outboxEvent.setClaimedAt(null);

        outboxEvent.setNextRetryAt(null);

        outboxEvent.setPublishedAt(LocalDateTime.now());

        outboxEventRepository.save(outboxEvent);
    }

    private void recoverStaleEvents() {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime cutoff = now.minusMinutes(5);

        int recovered = outboxEventRepository.releaseStaleEvents(OutboxStatus.PUBLISHING, OutboxStatus.PENDING, cutoff, now);

        if (recovered > 0) {

            System.out.println("Recovered " + recovered + " stale outbox events");
        }
    }

    private LocalDateTime calculateNextRetry(int retryCount) {

        long delaySeconds = Math.min(300, (long) Math.pow(2, retryCount));

        return LocalDateTime.now().plusSeconds(delaySeconds);
    }
}