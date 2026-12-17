package kh.com.banking.account.application.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import kh.com.banking.account.application.dto.request.DepositRequest;
import kh.com.banking.account.application.dto.request.OpenAccountRequest;
import kh.com.banking.account.application.dto.request.WithdrawRequest;
import kh.com.banking.account.application.dto.response.AccountResponse;
import kh.com.banking.account.application.dto.response.TransactionResponse;
import kh.com.banking.account.domain.exception.AccountNotFoundException;
import kh.com.banking.account.domain.exception.InsufficientBalanceException;
import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.model.AccountStatus;
import kh.com.banking.account.domain.model.TransactionType;
import kh.com.banking.account.domain.repository.AccountRepository;
import kh.com.banking.account.domain.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accounts;

    @Mock
    private TransactionRepository transactions;

    private AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService(accounts, transactions);
    }

    @Test
    void opensAnAccountAndSavesItWithoutAMovement() {
        AccountResponse response = service.open(new OpenAccountRequest("A-2001"));

        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.balance()).isEqualByComparingTo("0.00");
        verify(accounts).save(argThat(account -> account.getId().equals(response.id())));
        verifyNoInteractions(transactions);
    }

    @Test
    void savesTheBalanceAndMovementForADeposit() {
        Account account = Account.open("A-2002");
        when(accounts.findById(account.getId())).thenReturn(Optional.of(account));

        TransactionResponse response = service.deposit(
            account.getId(), new DepositRequest(new BigDecimal("25.00"))
        );

        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(response.balanceAfter()).isEqualByComparingTo("25.00");
        verify(accounts).save(account);
        verify(transactions).save(argThat(movement -> movement.id().equals(response.id())));
    }

    @Test
    void doesNotWriteWhenAWithdrawalIsRejected() {
        Account account = Account.open("A-2003");
        when(accounts.findById(account.getId())).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.withdraw(account.getId(), new WithdrawRequest(BigDecimal.ONE)))
            .isInstanceOf(InsufficientBalanceException.class);

        verify(accounts, never()).save(any());
        verifyNoInteractions(transactions);
    }

    @Test
    void reportsAnUnknownAccount() {
        UUID missingAccountId = UUID.randomUUID();
        when(accounts.findById(missingAccountId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.withdraw(missingAccountId, new WithdrawRequest(BigDecimal.ONE)))
            .isInstanceOf(AccountNotFoundException.class);

        verifyNoInteractions(transactions);
    }
}
