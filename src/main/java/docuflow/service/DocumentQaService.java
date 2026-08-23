package docuflow.service;

import docuflow.dto.DocumentAnswerResponse;
import docuflow.dto.DocumentResponse;
import docuflow.entity.Document;
import docuflow.repository.DocumentRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class DocumentQaService {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final DocumentRepository documentRepository;
    private final RedisTemplate<String, DocumentAnswerResponse> ragRedisTemplate;

    public DocumentQaService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder, DocumentRepository documentRepository,  RedisTemplate<String, DocumentAnswerResponse> ragRedisTemplate) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
        this.documentRepository = documentRepository;
        this.ragRedisTemplate = ragRedisTemplate;
    }

    public DocumentAnswerResponse ask(Long documentId, Long userId, String question) {
        long requestStart = System.currentTimeMillis();

        Document document = documentRepository
                .findById(documentId)
                .orElseThrow(() ->
                        new RuntimeException("Document not found"));

        if (!document.getUser().getId().equals(userId)) {
            throw new RuntimeException(
                    "You do not have access to this document"
            );
        }

        String cacheKey = buildCacheKey(userId, documentId, question);

        DocumentAnswerResponse cached = ragRedisTemplate.opsForValue().get(cacheKey);

        if (cached != null) {
            System.out.println("========== RAG CACHE HIT ==========");
            System.out.println("Key: " + cacheKey);
            return cached;
        }
        System.out.println("========== RAG CACHE MISS ==========");
        System.out.println("Key: " + cacheKey);

        SearchRequest searchRequest = SearchRequest.builder()
                        .query(question)
                        .topK(3)
                        .similarityThreshold(0.48)
                        .filterExpression("documentId == " + documentId + " && userId == " + userId)
                        .build();

        long searchStart = System.currentTimeMillis();

        List<org.springframework.ai.document.Document> chunks = vectorStore.similaritySearch(searchRequest);

        System.out.println("========== RETRIEVED CHUNKS ==========");

        for (org.springframework.ai.document.Document chunk : chunks) {
            System.out.println("chunkIndex=" + chunk.getMetadata().get("chunkIndex") + ", score=" + chunk.getScore() + ", distance=" + chunk.getMetadata().get("distance"));
        }

        long searchTime = System.currentTimeMillis() - searchStart;

        System.out.println("Vector search time: " + searchTime + " ms");

        if (chunks == null || chunks.isEmpty()) {
            return new DocumentAnswerResponse("I could not find relevant information in this document.", List.of());
        }

        String context = chunks.stream()
                .map(org.springframework.ai.document.Document::getText)
                .reduce("", (a, b) -> a + "\n\n---\n\n" + b);

        String prompt = """
                You are a document question-answering assistant.

                Answer the user's question using ONLY the provided
                document context.

                If the answer is not present in the context, say:
                "The document does not contain enough information to answer this."

                Do not invent facts.

                DOCUMENT CONTEXT:
                %s

                USER QUESTION:
                %s
                """.formatted(context, question);

        long llmStart = System.currentTimeMillis();

        String answer = chatClient
                .prompt()
                .user(prompt)
                .call()
                .content();

        long llmTime = System.currentTimeMillis() - llmStart;

        System.out.println("LLM generation time: " + llmTime + " ms");
        System.out.println(
                "Total RAG request time: " +
                        (System.currentTimeMillis() - requestStart) +
                        " ms"
        );

        List<DocumentAnswerResponse.Source> sources = chunks.stream()
                .map(chunk -> new DocumentAnswerResponse.Source((String) chunk.getMetadata()
                                .get("filename"), (Integer) chunk.getMetadata()
                                .get("chunkIndex")))
                .toList();

        DocumentAnswerResponse response = new DocumentAnswerResponse(answer, sources);

        ragRedisTemplate.opsForValue().set(cacheKey, response, Duration.ofMinutes(10));

        System.out.println("RAG response cached");

        return response;
    }

    private String buildCacheKey(Long userId, Long documentId, String question) {
        return "rag:" + userId + ":" + documentId + ":" + question.trim().toLowerCase();
    }
}