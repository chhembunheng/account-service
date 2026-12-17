package kh.com.banking.account.presentation.exception;

import kh.com.banking.account.domain.exception.AccountNotActiveException;
import kh.com.banking.account.domain.exception.AccountNotFoundException;
import kh.com.banking.account.domain.exception.InsufficientBalanceException;
import kh.com.banking.account.domain.exception.InvalidAmountException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccountNotFoundException.class)
    public ProblemDetail accountNotFound(AccountNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(InvalidAmountException.class)
    public ProblemDetail invalidInput(InvalidAmountException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({AccountNotActiveException.class, InsufficientBalanceException.class})
    public ProblemDetail conflict(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail duplicateAccountNumber() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Account number already exists");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail concurrentUpdate() {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            "Account changed during the operation"
        );
    }
}
