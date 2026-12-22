package kh.com.banking.account.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.repository.TransactionRepository;
import kh.com.banking.account.infrastructure.persistence.mapper.TransactionMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
        return findByAccountId(accountId, Pageable.unpaged());
    }

    @Override
    public List<Transaction> findByAccountId(UUID accountId, int page, int size) {
        return findByAccountId(accountId, PageRequest.of(page, size));
    }

    private List<Transaction> findByAccountId(UUID accountId, Pageable pageable) {
        return repository.findByAccountIdOrderByCreatedAtDescIdDesc(accountId, pageable).stream()
            .map(mapper::toDomain)
            .toList();
    }
}
