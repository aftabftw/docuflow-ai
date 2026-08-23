package docuflow.service;

import docuflow.entity.DocumentChunk;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DocumentEmbeddingService {

    private final VectorStore vectorStore;

    public DocumentEmbeddingService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void embedChunks(docuflow.entity.Document document, List<DocumentChunk> chunks) {

        String filter = "documentId == " + document.getId();

        System.out.println("Removing existing embeddings for document: " + document.getId());

        vectorStore.delete(filter);

        List<org.springframework.ai.document.Document> documents = chunks.stream().map(chunk ->
                                new org.springframework.ai.document.Document(chunk.getContent(), Map.of(
                                                "documentId", document.getId(),
                                                "chunkIndex", chunk.getChunkIndex(),
                                                "filename", document.getOriginalFilename(),
                                                "userId", document.getUser().getId())
                                ))
                .toList();

        vectorStore.add(documents);

        System.out.println("Embedded chunks: " + documents.size());
    }
}