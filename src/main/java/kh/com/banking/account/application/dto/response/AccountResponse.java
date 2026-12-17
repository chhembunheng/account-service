package kh.com.banking.account.application.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.model.AccountStatus;

public record AccountResponse(UUID id, String accountNumber, BigDecimal balance, AccountStatus status) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
            account.getId(),
            account.getAccountNumber(),
            account.getBalance().amount(),
            account.getStatus()
        );
    }
}
