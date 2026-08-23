package docuflow.dto;

import java.util.List;

public record DocumentAnswerResponse(String answer, List<Source> sources) {
    public record Source(String filename, Integer chunkIndex) {
    }
}