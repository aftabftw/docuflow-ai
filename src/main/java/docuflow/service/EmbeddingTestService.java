package docuflow.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmbeddingTestService {

    private final EmbeddingModel embeddingModel;
    private final VectorStore vectorStore;

    public EmbeddingTestService(EmbeddingModel embeddingModel, VectorStore vectorStore) {
        this.embeddingModel = embeddingModel;
        this.vectorStore = vectorStore;
    }

    public void test() {
        String text = """
                This is a test document for DocuFlow.
                It contains information about document processing.
                """;

        float[] embedding = embeddingModel.embed(text);

        System.out.println("Embedding dimensions: " + embedding.length);

        Document document = new Document(text, java.util.Map.of("test", true, "source", "embedding-test"));

        vectorStore.add(List.of(document));

        System.out.println("Document added to vector store");
    }
}