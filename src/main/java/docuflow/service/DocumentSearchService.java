package docuflow.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentSearchService {

    private final VectorStore vectorStore;

    public DocumentSearchService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<Document> search(String question, Long userId) {
        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(3)
                .filterExpression("userId == " + userId)
                .build();

        return vectorStore.similaritySearch(request);
    }
}