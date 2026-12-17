package kh.com.banking.account.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OpenAccountRequest(@NotBlank @Size(max = 20) String accountNumber) {
}
