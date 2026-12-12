package kh.com.banking.account.infrastructure.persistence.entity;

import kh.com.banking.account.domain.model.AccountStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@Getter
@Setter
@NoArgsConstructor
public class AccountJpaEntity {

    @Id
    private UUID id;

    @Column(
        name = "account_number",
        nullable = false,
        unique = true,
        length = 20,
        updatable = false
    )
    private String accountNumber;

    @Column(
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        length = 20
    )
    private AccountStatus status;

    @Version
    private Long version;
}