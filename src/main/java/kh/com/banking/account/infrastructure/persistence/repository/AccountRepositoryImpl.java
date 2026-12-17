package kh.com.banking.account.infrastructure.persistence.repository;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.repository.AccountRepository;
import kh.com.banking.account.infrastructure.persistence.mapper.AccountMapper;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepositoryImpl implements AccountRepository {

    private static final String ACCOUNT_NUMBER_CONSTRAINT = "uk_accounts_account_number";

    private final JpaAccountRepository repository;
    private final AccountMapper mapper;

    public AccountRepositoryImpl(JpaAccountRepository repository, AccountMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        return repository.findByAccountNumber(accountNumber).map(mapper::toDomain);
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        return repository.existsByAccountNumber(accountNumber);
    }

    @Override
    public void save(Account account) {
        if (account.getVersion() != null) {
            repository.save(mapper.toEntity(account));
            return;
        }

        try {
            repository.saveAndFlush(mapper.toEntity(account));
        } catch (DataIntegrityViolationException exception) {
            if (isAccountNumberConflict(exception)) {
                throw new DuplicateKeyException("Account number already exists", exception);
            }
            throw exception;
        }
    }

    private boolean isAccountNumberConflict(DataIntegrityViolationException exception) {
        if (exception.getCause() instanceof ConstraintViolationException violation) {
            String constraintName = violation.getConstraintName();
            return constraintName != null
                && constraintName.toLowerCase(Locale.ROOT).contains(ACCOUNT_NUMBER_CONSTRAINT);
        }
        return false;
    }
}
