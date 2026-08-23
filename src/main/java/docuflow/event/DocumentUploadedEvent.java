package docuflow.event;

public record DocumentUploadedEvent(Long documentId, Long userId) {
}