package kh.com.banking.account.domain.exception;

public class InvalidAmountException extends RuntimeException {

	public InvalidAmountException(String message) {
		super(message);
	}
}
