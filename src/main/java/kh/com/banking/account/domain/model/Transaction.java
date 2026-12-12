package kh.com.banking.account.domain.model;

import kh.com.banking.account.domain.valueobject.Money;
import kh.com.banking.account.domain.exception.InvalidAmountException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Transaction(
    UUID id,
    UUID accountId,
    TransactionType type,
    Money amount,
    Money balanceBefore,
    Money balanceAfter,
    Instant createdAt
) {

    // Compact constructor
    public Transaction {

        Objects.requireNonNull(id);
        Objects.requireNonNull(accountId);
        Objects.requireNonNull(type);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(balanceBefore);
        Objects.requireNonNull(balanceAfter);
        Objects.requireNonNull(createdAt);

        if (amount.isZero()) {
            throw new InvalidAmountException(
                "Transaction amount must be greater than zero"
            );
        }

        Money expectedBalance = switch (type) {
            case DEPOSIT -> balanceBefore.add(amount);
            case WITHDRAWAL -> balanceBefore.subtract(amount);
        };

        if (!expectedBalance.equals(balanceAfter)) {
            throw new IllegalArgumentException(
                "Inconsistent transaction balances"
            );
        }
    }

    // Static factory method
    public static Transaction create(
        UUID accountId,
        TransactionType type,
        Money amount,
        Money balanceBefore,
        Money balanceAfter
    ) {
        return new Transaction(
            UUID.randomUUID(),
            accountId,
            type,
            amount,
            balanceBefore,
            balanceAfter,
            Instant.now()
        );
    }
}