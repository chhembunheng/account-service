package kh.com.banking.account.domain.repository;

import kh.com.banking.account.domain.model.Account;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {

    Optional<Account> findById(UUID id);

    Optional<Account> findByAccountNumber(
        String accountNumber
    );

    boolean existsByAccountNumber(
        String accountNumber
    );

    void save(Account account);
}