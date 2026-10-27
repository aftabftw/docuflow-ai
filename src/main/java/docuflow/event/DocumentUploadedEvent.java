package docuflow.event;

import java.util.UUID;

public record DocumentUploadedEvent(UUID eventId, Long documentId, Long userId) {
}