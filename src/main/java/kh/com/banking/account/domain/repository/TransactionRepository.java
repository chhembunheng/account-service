package kh.com.banking.account.domain.repository;

import kh.com.banking.account.domain.model.Transaction;

import java.util.List;
import java.util.UUID;

public interface TransactionRepository {

    void save(Transaction transaction);

    List<Transaction> findByAccountId(UUID accountId);

    List<Transaction> findByAccountId(UUID accountId, int page, int size);
}