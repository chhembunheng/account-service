package kh.com.banking.account.domain.valueobject;

import kh.com.banking.account.domain.exception.InvalidAmountException;
import kh.com.banking.account.domain.exception.InsufficientBalanceException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Money(BigDecimal amount) {

    public Money {

        if (amount == null) {
            throw new InvalidAmountException(
                "Amount is required"
            );
        }

        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException(
                "Amount cannot be negative"
            );
        }

        try {
            amount = amount.setScale(
                2,
                RoundingMode.UNNECESSARY
            );
        } catch (ArithmeticException exception) {
            throw new InvalidAmountException(
                "Amount cannot contain fractions of a cent"
            );
        }

        if (amount.precision() > 19) {
            throw new InvalidAmountException(
                "Amount exceeds the supported monetary limit"
            );
        }
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO);
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount);
    }

    public Money add(Money money) {
        return new Money(
            this.amount.add(money.amount())
        );
    }

    public Money subtract(Money money) {

        if (isLessThan(money)) {
            throw new InsufficientBalanceException();
        }

        return new Money(
            this.amount.subtract(money.amount())
        );
    }

    public boolean isLessThan(Money money) {
        return this.amount.compareTo(
            money.amount()
        ) < 0;
    }

    public boolean isZero() {
        return this.amount.compareTo(
            BigDecimal.ZERO
        ) == 0;
    }
}