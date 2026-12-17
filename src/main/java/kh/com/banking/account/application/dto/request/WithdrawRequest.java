package kh.com.banking.account.application.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record WithdrawRequest(@NotNull @Positive BigDecimal amount) {
}
