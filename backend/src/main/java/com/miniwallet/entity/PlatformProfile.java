package com.miniwallet.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_profile")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"owner"})
public class PlatformProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, unique = true)
    private User owner;

    @Column(nullable = false, length = 120)
    private String platformName;

    // TODO: SECURITY - Apply field-level masking/encryption for sensitive tax identifiers
    @Column(nullable = false, length = 64)
    private String taxId;

    @Column(nullable = false, precision = 6, scale = 4)
    @Builder.Default
    private BigDecimal feeRate = new BigDecimal("0.0050");

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.feeRate == null) {
            this.feeRate = new BigDecimal("0.0050");
        }
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
