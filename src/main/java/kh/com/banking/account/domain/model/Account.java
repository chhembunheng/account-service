package kh.com.banking.account.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public class Account {

    private final UUID id;
    private final String accountNumber;

    private BigDecimal balance;
    private AccountStatus status;

    public Account(String accountNumber) {

        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException(
                "Account number is required"
            );
        }

        this.id = UUID.randomUUID();
        this.accountNumber = accountNumber;
        this.balance = new BigDecimal("0.00");
        this.status = AccountStatus.ACTIVE;
    }

    public void deposit(BigDecimal amount) {

        validateAccountStatus();
        amount = validateAmount(amount);

        this.balance = this.balance.add(amount);
    }

    public void withdraw(BigDecimal amount) {

        validateAccountStatus();
        amount = validateAmount(amount);

        if (this.balance.compareTo(amount) < 0) {
            throw new IllegalStateException(
                "Insufficient balance"
            );
        }

        this.balance = this.balance.subtract(amount);
    }

    public void freeze() {
        validateAccountStatus();

        this.status = AccountStatus.FROZEN;
    }

    public void unfreeze() {

        if (this.status != AccountStatus.FROZEN) {
            throw new IllegalStateException(
                "Account is not frozen"
            );
        }

        this.status = AccountStatus.ACTIVE;
    }

    public void close() {

        validateAccountStatus();

        if (this.balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException(
                "Account balance must be zero"
            );
        }

        this.status = AccountStatus.CLOSED;
    }

    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null ||
            amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                "Amount must be greater than zero"
            );
        }

        return amount.setScale(
            2,
            RoundingMode.UNNECESSARY
        );
    }

    private void validateAccountStatus() {

        if (this.status != AccountStatus.ACTIVE) {
            throw new IllegalStateException(
                "Account is not active"
            );
        }
    }

    public UUID getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public AccountStatus getStatus() {
        return status;
    }
}