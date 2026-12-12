package kh.com.banking.account.domain.exception;

public class AccountNotActiveException extends RuntimeException {

	public AccountNotActiveException() {
		super("Account is not active");
	}
	
}
