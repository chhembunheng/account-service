package kh.com.banking.account.infrastructure.persistence.mapper;

import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.valueobject.Money;
import kh.com.banking.account.infrastructure.persistence.entity.TransactionJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public Transaction toDomain(TransactionJpaEntity entity) {
        return new Transaction(
            entity.getId(),
            entity.getAccountId(),
            entity.getType(),
            Money.of(entity.getAmount()),
            Money.of(entity.getBalanceBefore()),
            Money.of(entity.getBalanceAfter()),
            entity.getCreatedAt()
        );
    }

    public TransactionJpaEntity toEntity(Transaction transaction) {
        TransactionJpaEntity entity = new TransactionJpaEntity();
        entity.setId(transaction.id());
        entity.setAccountId(transaction.accountId());
        entity.setType(transaction.type());
        entity.setAmount(transaction.amount().amount());
        entity.setBalanceBefore(transaction.balanceBefore().amount());
        entity.setBalanceAfter(transaction.balanceAfter().amount());
        entity.setCreatedAt(transaction.createdAt());
        return entity;
    }
}
