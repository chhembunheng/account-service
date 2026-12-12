package kh.com.banking.account.infrastructure.persistence.entity;

import kh.com.banking.account.domain.model.TransactionType;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "transactions",
    indexes = {
        @Index(
            name = "idx_transactions_account_id",
            columnList = "account_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class TransactionJpaEntity {

    @Id
    private UUID id;

    @Column(
        name = "account_id",
        nullable = false,
        updatable = false
    )
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        length = 20,
        updatable = false
    )
    private TransactionType type;

    @Column(
        nullable = false,
        precision = 19,
        scale = 2,
        updatable = false
    )
    private BigDecimal amount;

    @Column(
        name = "balance_before",
        nullable = false,
        precision = 19,
        scale = 2,
        updatable = false
    )
    private BigDecimal balanceBefore;

    @Column(
        name = "balance_after",
        nullable = false,
        precision = 19,
        scale = 2,
        updatable = false
    )
    private BigDecimal balanceAfter;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;
}