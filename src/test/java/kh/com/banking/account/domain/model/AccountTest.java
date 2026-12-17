package kh.com.banking.account.domain.model;

import java.math.BigDecimal;

import kh.com.banking.account.domain.exception.AccountNotActiveException;
import kh.com.banking.account.domain.exception.InsufficientBalanceException;
import kh.com.banking.account.domain.valueobject.Money;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    @Test
    void opensAnActiveAccountWithAZeroBalance() {
        Account account = Account.open("A-1001");

        assertThat(account.getId()).isNotNull();
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(account.getBalance()).isEqualTo(Money.zero());
    }

    @Test
    void recordsBalancesBeforeAndAfterMovingMoney() {
        Account account = Account.open("A-1002");
        Transaction deposit = account.deposit(Money.of(new BigDecimal("100.00")));
        Transaction withdrawal = account.withdraw(Money.of(new BigDecimal("30.00")));

        assertThat(deposit.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(withdrawal.type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(withdrawal.accountId()).isEqualTo(account.getId());
        assertThat(withdrawal.balanceBefore().amount()).isEqualByComparingTo("100.00");
        assertThat(withdrawal.balanceAfter().amount()).isEqualByComparingTo("70.00");
        assertThat(account.getBalance()).isEqualTo(withdrawal.balanceAfter());
    }

    @Test
    void rejectsInsufficientFundsAndFrozenAccountsWithoutChangingTheBalance() {
        Account account = Account.open("A-1003");
        account.deposit(Money.of(BigDecimal.TEN));

        assertThatThrownBy(() -> account.withdraw(Money.of(new BigDecimal("20.00"))))
            .isInstanceOf(InsufficientBalanceException.class);

        account.freeze();

        assertThatThrownBy(() -> account.withdraw(Money.of(BigDecimal.ONE)))
            .isInstanceOf(AccountNotActiveException.class);
        assertThat(account.getBalance().amount()).isEqualByComparingTo("10.00");
    }
}
