package docuflow.service;

import docuflow.entity.Document;
import docuflow.entity.DocumentChunk;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentEmbeddingService {

    private final VectorStore vectorStore;

    public DocumentEmbeddingService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void embedChunks(
            Document document,
            List<DocumentChunk> chunks) {

        List<org.springframework.ai.document.Document> documents =
                chunks.stream()
                        .map(chunk -> {
                            String key = "docuflow-document:"
                                    + document.getId()
                                    + ":chunk:"
                                    + chunk.getChunkIndex();

                            // The same document and chunk index always
                            // produce the same valid UUID.
                            String vectorId = UUID.nameUUIDFromBytes(
                                    key.getBytes(StandardCharsets.UTF_8)
                            ).toString();

                            return new org.springframework.ai.document.Document(
                                    vectorId,
                                    chunk.getContent(),
                                    Map.of(
                                            "documentId", document.getId(),
                                            "chunkIndex", chunk.getChunkIndex(),
                                            "filename",
                                            document.getOriginalFilename(),
                                            "userId", document.getUser().getId()
                                    )
                            );
                        })
                        .toList();

        if (documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "No chunks to embed for document: "
                            + document.getId()
            );
        }

        // PgVectorStore upserts records with matching IDs.
        // Do not delete the old vectors before this operation.
        vectorStore.add(documents);

        System.out.println(
                "Embedded chunks for document "
                        + document.getId()
                        + ": " + documents.size()
        );
    }
}