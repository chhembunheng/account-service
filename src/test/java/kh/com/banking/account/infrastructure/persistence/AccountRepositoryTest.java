package kh.com.banking.account.infrastructure.persistence;

import java.math.BigDecimal;

import kh.com.banking.account.application.dto.request.DepositRequest;
import kh.com.banking.account.application.dto.request.OpenAccountRequest;
import kh.com.banking.account.application.dto.request.WithdrawRequest;
import kh.com.banking.account.application.service.AccountService;
import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.model.TransactionType;
import kh.com.banking.account.domain.repository.AccountRepository;
import kh.com.banking.account.domain.repository.TransactionRepository;
import kh.com.banking.account.domain.valueobject.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accounts;

    @Autowired
    private TransactionRepository transactions;

    @Autowired
    private AccountService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void restoresAccountsAndMovementHistoryAfterCommittedOperations() {
        var opened = service.open(new OpenAccountRequest("A-3001"));
        service.deposit(opened.id(), new DepositRequest(new BigDecimal("100.00")));
        var withdrawal = service.withdraw(opened.id(), new WithdrawRequest(new BigDecimal("30.00")));

        Account restored = accounts.findByAccountNumber("A-3001").orElseThrow();
        assertThat(restored.getId()).isEqualTo(opened.id());
        assertThat(restored.getBalance().amount()).isEqualByComparingTo("70.00");
        assertThat(restored.getVersion()).isEqualTo(2L);

        assertThat(transactions.findByAccountId(opened.id()))
            .extracting(Transaction::type)
            .containsExactly(TransactionType.WITHDRAWAL, TransactionType.DEPOSIT);
        assertThat(transactions.findByAccountId(opened.id()).getFirst().id())
            .isEqualTo(withdrawal.id());
    }

    @Test
    void databaseRejectsADuplicateAccountNumber() {
        accounts.save(Account.open("A-3002"));

        assertThatThrownBy(() -> accounts.save(Account.open("A-3002")))
            .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void rejectsAnUpdateBasedOnAnOutdatedAccountVersion() {
        Account opened = Account.open("A-3003");
        accounts.save(opened);
        Account first = accounts.findById(opened.getId()).orElseThrow();
        Account outdated = accounts.findById(opened.getId()).orElseThrow();

        first.deposit(Money.of(BigDecimal.TEN));
        accounts.save(first);
        outdated.deposit(Money.of(BigDecimal.ONE));

        assertThatThrownBy(() -> accounts.save(outdated))
            .isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(accounts.findById(opened.getId()).orElseThrow().getBalance().amount())
            .isEqualByComparingTo("10.00");
    }

    @Test
    void rollsBackTheBalanceWhenTheMovementCannotBeSaved() {
        var opened = service.open(new OpenAccountRequest("A-3004"));
        jdbc.execute("ALTER TABLE transactions ADD CONSTRAINT test_reject_amount CHECK (amount <> 13)");

        try {
            assertThatThrownBy(() -> service.deposit(opened.id(), new DepositRequest(new BigDecimal("13.00"))))
                .isInstanceOf(DataIntegrityViolationException.class);

            Account restored = accounts.findById(opened.id()).orElseThrow();
            assertThat(restored.getBalance()).isEqualTo(Money.zero());
            assertThat(restored.getVersion()).isZero();
            assertThat(transactions.findByAccountId(opened.id())).isEmpty();
        } finally {
            jdbc.execute("ALTER TABLE transactions DROP CONSTRAINT test_reject_amount");
        }
    }
}
