package docuflow.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String filename;

    private String originalFilename;

    private String contentType;

    private Long fileSize;

    @Enumerated(EnumType.STRING)
    private DocumentStatus status;

    private String storageKey;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(length = 2000)
    private String failureReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
}