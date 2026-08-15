package docuflow.controller;

import docuflow.dto.DocumentResponse;
import docuflow.service.DocumentService;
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

    public DocumentController(
            DocumentService documentService
    ) {
        this.documentService = documentService;
    }

    @PostMapping
    public DocumentResponse upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails userDetails
    ) throws IOException {

        return documentService.upload(
                file,
                userDetails
        );
    }

    @GetMapping
    public List<DocumentResponse> getMyDocuments(
            @AuthenticationPrincipal UserDetails userDetails
    ) {

        return documentService.getMyDocuments(
                userDetails
        );
    }
}