package docuflow.dto;

import jakarta.validation.constraints.NotBlank;

public record AskDocumentRequest(@NotBlank String question) {
}