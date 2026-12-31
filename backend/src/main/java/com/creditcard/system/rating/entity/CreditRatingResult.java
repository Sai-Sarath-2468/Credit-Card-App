package com.creditcard.system.rating.entity;

import com.creditcard.system.application.entity.CreditCardApplication;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_rating_results", uniqueConstraints = @UniqueConstraint(
        name = "uk_credit_rating_application", columnNames = "application_id"))
@Getter
@Setter
@NoArgsConstructor
public class CreditRatingResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ratingId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private CreditCardApplication application;

    @Column(nullable = false)
    private int creditScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private RatingOutcome outcome;

    @Column(precision = 12, scale = 2)
    private BigDecimal approvedLimit;

    @Column(nullable = false, updatable = false)
    private LocalDateTime calculatedAt;

    @PrePersist
    protected void onCreate() {
        calculatedAt = LocalDateTime.now();
    }
}
