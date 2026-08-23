package docuflow.service;

import org.springframework.stereotype.Service;

@Service
public class DocumentProcessingService {

    private final DocumentStatusService documentStatusService;
    private final DocumentProcessingTransactionService transactionService;

    public DocumentProcessingService(DocumentStatusService documentStatusService, DocumentProcessingTransactionService transactionService) {
        this.documentStatusService = documentStatusService;
        this.transactionService = transactionService;
    }

    public void process(Long documentId) {
        System.out.println("Starting processing for document: " + documentId);

        // Idempotency check
        if (documentStatusService.isProcessed(documentId)) {
            System.out.println("Document " + documentId + " already processed. Skipping.");
            return;
        }

        documentStatusService.markProcessing(documentId);

        try {
            transactionService.process(documentId);

            documentStatusService.markProcessed(documentId);

            System.out.println("Document " + documentId + " processing completed");

        } catch (Exception e) {

            System.err.println("Document processing failed: " + documentId);

            e.printStackTrace();

            documentStatusService.markFailed(documentId);

            throw new RuntimeException("Document processing failed: " + documentId, e);
        }
    }
}