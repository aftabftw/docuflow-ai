package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentChunk;
import docuflow.entity.DocumentContent;
import docuflow.entity.DocumentStatus;
import docuflow.entity.ProcessedEvent;
import docuflow.event.DocumentUploadedEvent;
import docuflow.repository.DocumentChunkRepository;
import docuflow.repository.DocumentContentRepository;
import docuflow.repository.DocumentRepository;
import docuflow.repository.ProcessedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentProcessingTransactionService {

    private final DocumentRepository documentRepository;
    private final PdfTextExtractor pdfTextExtractor;
    private final DocumentContentRepository documentContentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final DocumentChunkingService documentChunkingService;
    private final DocumentEmbeddingService documentEmbeddingService;
    private final StorageService storageService;
    private final ProcessedEventRepository processedEventRepository;

    public DocumentProcessingTransactionService(
            DocumentRepository documentRepository,
            PdfTextExtractor pdfTextExtractor,
            DocumentContentRepository documentContentRepository,
            DocumentChunkRepository documentChunkRepository,
            DocumentChunkingService documentChunkingService,
            DocumentEmbeddingService documentEmbeddingService,
            StorageService storageService,
            ProcessedEventRepository processedEventRepository) {
        this.documentRepository = documentRepository;
        this.pdfTextExtractor = pdfTextExtractor;
        this.documentContentRepository = documentContentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.documentChunkingService = documentChunkingService;
        this.documentEmbeddingService = documentEmbeddingService;
        this.storageService = storageService;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void process(DocumentUploadedEvent event) throws IOException {

        /*
         * Idempotency check.
         *
         * If Kafka redelivers the same event, the event ID
         * already exists and the entire processing is skipped.
         */
        // Lock the document row first.
        Document document = documentRepository.findByIdForUpdate(event.documentId()).orElseThrow(() -> new RuntimeException("Document not found: " + event.documentId()));

        // Check idempotency after acquiring the lock.
        if (processedEventRepository.existsById(event.eventId())) {
            System.out.println(
                    "Event already processed. Skipping: " + event.eventId()
            );
            return;
        }

       // Document document = documentRepository.findById(event.documentId()).orElseThrow(() -> new RuntimeException("Document not found: " + event.documentId()));

        /*
         * Mark document as PROCESSING inside the SAME
         * transaction as the rest of the processing.
         */

        document.setStatus(DocumentStatus.PROCESSING);

        documentRepository.save(document);

        try (InputStream inputStream = storageService.download(document.getStorageKey())) {
            String text = pdfTextExtractor.extract(inputStream);

            System.out.println("Extracted characters: " + text.length());

            DocumentContent content = new DocumentContent();

            content.setDocument(document);
            content.setExtractedText(text);
            content.setCreatedAt(LocalDateTime.now());
            content.setUpdatedAt(LocalDateTime.now());

            documentContentRepository.save(content);

            List<String> chunks = documentChunkingService.chunk(text);

            System.out.println("Total chunks: " + chunks.size());

            List<DocumentChunk> savedChunks = new ArrayList<>();

            for (int i = 0; i < chunks.size(); i++) {

                DocumentChunk chunk = new DocumentChunk();

                chunk.setDocument(document);
                chunk.setChunkIndex(i);
                chunk.setContent(chunks.get(i));

                savedChunks.add(documentChunkRepository.save(chunk));
            }

            documentEmbeddingService.embedChunks(document, savedChunks);
        }

        /*
         * Mark the document as successfully processed.
         */

        document.setStatus(DocumentStatus.PROCESSED);

        documentRepository.save(document);

        /*
         * Record the Kafka event as processed.
         *
         * This happens in the SAME transaction.
         */
        ProcessedEvent processedEvent = new ProcessedEvent();

        processedEvent.setEventId(event.eventId());

        processedEvent.setEventType("DOCUMENT_UPLOADED");

        processedEvent.setProcessedAt(LocalDateTime.now());

        processedEventRepository.save(processedEvent);
    }
}