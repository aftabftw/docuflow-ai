package docuflow.service;

import docuflow.event.DocumentUploadedEvent;
import org.springframework.stereotype.Service;

@Service
public class DocumentProcessingService {

    private final DocumentProcessingTransactionService transactionService;

    public DocumentProcessingService(DocumentProcessingTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    public void process(DocumentUploadedEvent event) {
        System.out.println("Starting processing for document: " + event.documentId());

        try {
            transactionService.process(event);

            System.out.println("Document " + event.documentId() + " processing completed");

        } catch (Exception e) {

            System.err.println("Document processing failed: " + event.documentId());

            e.printStackTrace();

            throw new RuntimeException("Document processing failed: " + event.documentId(), e);
        }
    }
}