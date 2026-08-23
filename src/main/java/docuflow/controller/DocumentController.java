package docuflow.controller;

import docuflow.dto.AskDocumentRequest;
import docuflow.dto.DocumentAnswerResponse;
import docuflow.dto.DocumentResponse;
import docuflow.entity.User;
import docuflow.repository.UserRepository;
import docuflow.service.DocumentQaService;
import docuflow.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentQaService documentQaService;
    private final UserRepository userRepository;

    public DocumentController(DocumentService documentService, DocumentQaService documentQaService, UserRepository userRepository) {
        this.documentService = documentService;
        this.documentQaService = documentQaService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public DocumentResponse upload(@RequestParam("file") MultipartFile file, @AuthenticationPrincipal UserDetails userDetails) throws IOException {
        return documentService.upload(file, userDetails);
    }

    @GetMapping
    public List<DocumentResponse> getMyDocuments(@AuthenticationPrincipal UserDetails userDetails) {
        return documentService.getMyDocuments(userDetails);
    }

    @PostMapping("/{id}/ask")
    public DocumentAnswerResponse ask(@PathVariable Long id, @Valid @RequestBody AskDocumentRequest request, @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow(() -> new RuntimeException("User not found"));

        return documentQaService.ask(id, user.getId(), request.question());
    }
}