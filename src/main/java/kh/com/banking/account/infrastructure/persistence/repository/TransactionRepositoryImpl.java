package kh.com.banking.account.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.repository.TransactionRepository;
import kh.com.banking.account.infrastructure.persistence.mapper.TransactionMapper;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionRepositoryImpl implements TransactionRepository {

    private final JpaTransactionRepository repository;
    private final TransactionMapper mapper;

    public TransactionRepositoryImpl(JpaTransactionRepository repository, TransactionMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(Transaction transaction) {
        repository.save(mapper.toEntity(transaction));
    }

    @Override
    public List<Transaction> findByAccountId(UUID accountId) {
        return repository.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
            .map(mapper::toDomain)
            .toList();
    }
}
