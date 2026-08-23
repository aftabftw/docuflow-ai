package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentChunk;
import docuflow.entity.DocumentContent;
import docuflow.repository.DocumentChunkRepository;
import docuflow.repository.DocumentContentRepository;
import docuflow.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Path;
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

    public DocumentProcessingTransactionService(DocumentRepository documentRepository, PdfTextExtractor pdfTextExtractor,
            DocumentContentRepository documentContentRepository, DocumentChunkRepository documentChunkRepository, DocumentChunkingService documentChunkingService,
            DocumentEmbeddingService documentEmbeddingService) {
        this.documentRepository = documentRepository;
        this.pdfTextExtractor = pdfTextExtractor;
        this.documentContentRepository = documentContentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.documentChunkingService = documentChunkingService;
        this.documentEmbeddingService = documentEmbeddingService;
    }

    @Transactional
    public void process(Long documentId) throws IOException {

        Document document = documentRepository.findById(documentId).orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        String text = pdfTextExtractor.extract(Path.of(document.getStoragePath()));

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
}