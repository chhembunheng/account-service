package kh.com.banking.account.infrastructure.persistence.repository;

import kh.com.banking.account.infrastructure.persistence.entity.TransactionJpaEntity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JpaTransactionRepository extends JpaRepository<TransactionJpaEntity, UUID> {

    List<TransactionJpaEntity> findByAccountIdOrderByCreatedAtDescIdDesc(UUID accountId, Pageable pageable);
}