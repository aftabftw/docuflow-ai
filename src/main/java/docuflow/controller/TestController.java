package docuflow.controller;

import docuflow.entity.User;
import docuflow.repository.UserRepository;
import docuflow.service.DocumentSearchService;
import docuflow.service.EmbeddingTestService;
import docuflow.service.UserService;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TestController {

    private final EmbeddingTestService embeddingTestService;
    private final DocumentSearchService documentSearchService;
    private final UserRepository userRepository;


    public TestController(EmbeddingTestService embeddingTestService, DocumentSearchService documentSearchService, UserRepository userRepository) {
        this.embeddingTestService = embeddingTestService;
        this.documentSearchService = documentSearchService;
        this.userRepository = userRepository;
    }

    @GetMapping("/test/embedding")
    public String testEmbedding() {
        embeddingTestService.test();
        return "Embedding test completed";
    }

    @GetMapping("/test/search")
    public List<Document> search(@RequestParam String question, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
        return documentSearchService.search(question, user.getId());
    }

    @GetMapping("/api/v1/test")
    public String test() {
        return "JWT authentication is working";
    }
}