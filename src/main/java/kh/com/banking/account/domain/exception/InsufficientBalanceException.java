package kh.com.banking.account.domain.exception;

public class InsufficientBalanceException extends RuntimeException {

	public InsufficientBalanceException() {
		super("Insufficient account balance");
	}
}
