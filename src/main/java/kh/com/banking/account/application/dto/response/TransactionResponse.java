package kh.com.banking.account.application.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.model.TransactionType;

public record TransactionResponse(
    UUID id,
    UUID accountId,
    TransactionType type,
    BigDecimal amount,
    BigDecimal balanceBefore,
    BigDecimal balanceAfter,
    Instant createdAt
) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
            transaction.id(),
            transaction.accountId(),
            transaction.type(),
            transaction.amount().amount(),
            transaction.balanceBefore().amount(),
            transaction.balanceAfter().amount(),
            transaction.createdAt()
        );
    }
}
