package kh.com.banking.account.domain.valueobject;

import java.math.BigDecimal;

import kh.com.banking.account.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void normalizesAmountsAndPreservesTheOriginalValueWhenAdding() {
        Money money = Money.of(new BigDecimal("30"));

        assertThat(money).isEqualTo(Money.of(new BigDecimal("30.00")));
        assertThat(money.add(Money.of(BigDecimal.TEN)).amount()).isEqualByComparingTo("40.00");
        assertThat(money.amount()).isEqualByComparingTo("30.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "0.001", "100000000000000000.00"})
    void rejectsAmountsThatCannotBeRepresented(String amount) {
        assertThatThrownBy(() -> Money.of(new BigDecimal(amount)))
            .isInstanceOf(InvalidAmountException.class);
    }
}
