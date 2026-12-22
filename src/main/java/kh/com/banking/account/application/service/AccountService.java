package kh.com.banking.account.application.service;

import java.util.List;
import java.util.UUID;

import kh.com.banking.account.application.dto.request.DepositRequest;
import kh.com.banking.account.application.dto.request.OpenAccountRequest;
import kh.com.banking.account.application.dto.request.WithdrawRequest;
import kh.com.banking.account.application.dto.response.AccountResponse;
import kh.com.banking.account.application.dto.response.TransactionResponse;
import kh.com.banking.account.domain.exception.AccountNotFoundException;
import kh.com.banking.account.domain.model.Account;
import kh.com.banking.account.domain.model.Transaction;
import kh.com.banking.account.domain.repository.AccountRepository;
import kh.com.banking.account.domain.repository.TransactionRepository;
import kh.com.banking.account.domain.valueobject.Money;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(
        AccountRepository accountRepository,
        TransactionRepository transactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public AccountResponse open(OpenAccountRequest request) {
        Account account = Account.open(request.accountNumber());

        if (accountRepository.existsByAccountNumber(account.getAccountNumber())) {
            throw new DuplicateKeyException("Account number already exists");
        }

        accountRepository.save(account);
        return AccountResponse.from(account);
    }

    @Transactional
    public TransactionResponse deposit(UUID accountId, DepositRequest request) {
        Account account = findAccount(accountId);
        Transaction deposit = account.deposit(Money.of(request.amount()));
        return saveMovement(account, deposit);
    }

    @Transactional
    public TransactionResponse withdraw(UUID accountId, WithdrawRequest request) {
        Account account = findAccount(accountId);
        Transaction withdrawal = account.withdraw(Money.of(request.amount()));
        return saveMovement(account, withdrawal);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> transactionHistory(UUID accountId, int page, int size) {
        findAccount(accountId);
        return transactionRepository.findByAccountId(accountId, page, size).stream()
            .map(TransactionResponse::from)
            .toList();
    }

    private Account findAccount(UUID accountId) {
        return accountRepository.findById(accountId)
            .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private TransactionResponse saveMovement(Account account, Transaction movement) {
        accountRepository.save(account);
        transactionRepository.save(movement);
        return TransactionResponse.from(movement);
    }
}
