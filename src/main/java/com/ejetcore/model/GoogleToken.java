package com.ejetcore.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name = "google_tokens")
@Data
public class GoogleToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Lob
    private String accessTokenEncrypted;

    @Column(name = "access_expires_at", columnDefinition = "datetime")
    private Instant accessExpiresAt;

    @Column(name = "created_at", columnDefinition = "datetime")
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", columnDefinition = "datetime")
    private Instant updatedAt = Instant.now();

    // getters/setters...
}
