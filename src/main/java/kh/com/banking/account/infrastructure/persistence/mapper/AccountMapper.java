package kh.com.banking.account.infrastructure.persistence.mapper;

import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.valueobject.Money;
import kh.com.banking.account.infrastructure.persistence.entity.AccountJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    public Account toDomain(AccountJpaEntity entity) {
        return Account.restore(
            entity.getId(),
            entity.getAccountNumber(),
            Money.of(entity.getBalance()),
            entity.getStatus(),
            entity.getVersion()
        );
    }

    public AccountJpaEntity toEntity(Account account) {
        AccountJpaEntity entity = new AccountJpaEntity();
        entity.setId(account.getId());
        entity.setAccountNumber(account.getAccountNumber());
        entity.setBalance(account.getBalance().amount());
        entity.setStatus(account.getStatus());
        entity.setVersion(account.getVersion());
        return entity;
    }
}
