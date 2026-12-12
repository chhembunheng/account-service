package kh.com.banking.account.domain.model;

import kh.com.banking.account.domain.valueobject.Money;
import kh.com.banking.account.domain.exception.AccountNotActiveException;
import kh.com.banking.account.domain.exception.InvalidAmountException;
import kh.com.banking.account.domain.exception.InsufficientBalanceException;

import java.util.Objects;
import java.util.UUID;

public class Account {

    private final UUID id;
    private final String accountNumber;

    private Money balance;
    private AccountStatus status;

    private final Long version;

    // Private constructor
    private Account(
        UUID id,
        String accountNumber,
        Money balance,
        AccountStatus status,
        Long version
    ) {

        this.id = Objects.requireNonNull(id);

        if (accountNumber == null ||
            accountNumber.isBlank() ||
            accountNumber.length() > 20) {

            throw new IllegalArgumentException(
                "Invalid account number"
            );
        }

        this.accountNumber = accountNumber;
        this.balance = Objects.requireNonNull(balance);
        this.status = Objects.requireNonNull(status);
        this.version = version;

        if (status == AccountStatus.CLOSED &&
            !balance.isZero()) {

            throw new IllegalArgumentException(
                "Closed account must have zero balance"
            );
        }
    }

    // Open a new account
    public static Account open(String accountNumber) {

        return new Account(
            UUID.randomUUID(),
            accountNumber,
            Money.zero(),
            AccountStatus.ACTIVE,
            null
        );
    }

    // Restore an existing account from database
    public static Account restore(
        UUID id,
        String accountNumber,
        Money balance,
        AccountStatus status,
        Long version
    ) {

        Objects.requireNonNull(version);

        return new Account(
            id,
            accountNumber,
            balance,
            status,
            version
        );
    }

    // Deposit money
    public Transaction deposit(Money amount) {

        validateActiveAccount();
        validateAmount(amount);

        Money balanceBefore = this.balance;

        this.balance = this.balance.add(amount);

        return Transaction.create(
            this.id,
            TransactionType.DEPOSIT,
            amount,
            balanceBefore,
            this.balance
        );
    }

    // Withdraw money
    public Transaction withdraw(Money amount) {

        validateActiveAccount();
        validateAmount(amount);

        if (this.balance.isLessThan(amount)) {
            throw new InsufficientBalanceException();
        }

        Money balanceBefore = this.balance;

        this.balance = this.balance.subtract(amount);

        return Transaction.create(
            this.id,
            TransactionType.WITHDRAWAL,
            amount,
            balanceBefore,
            this.balance
        );
    }

    // Freeze account
    public void freeze() {

        validateActiveAccount();

        this.status = AccountStatus.FROZEN;
    }

    // Unfreeze account
    public void unfreeze() {

        if (this.status != AccountStatus.FROZEN) {
            throw new IllegalStateException(
                "Account is not frozen"
            );
        }

        this.status = AccountStatus.ACTIVE;
    }

    // Close account
    public void close() {

        validateActiveAccount();

        if (!this.balance.isZero()) {
            throw new IllegalStateException(
                "Account balance must be zero"
            );
        }

        this.status = AccountStatus.CLOSED;
    }

    // Validate account status
    private void validateActiveAccount() {

        if (this.status != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException();
        }
    }

    // Validate transaction amount
    private void validateAmount(Money amount) {

        if (amount == null || amount.isZero()) {
            throw new InvalidAmountException(
                "Amount must be greater than zero"
            );
        }
    }

    // Getters
    public UUID getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public Money getBalance() {
        return balance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }
}