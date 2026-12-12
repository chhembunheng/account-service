package kh.com.banking.account.infrastructure.persistence.repository;

import kh.com.banking.account.infrastructure.persistence.entity.AccountJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JpaAccountRepository extends JpaRepository<AccountJpaEntity, UUID> {

    Optional<AccountJpaEntity> findByAccountNumber(
        String accountNumber
    );

    boolean existsByAccountNumber(
        String accountNumber
    );
}