package kh.com.banking.account;

import java.math.BigDecimal;
import java.util.UUID;

import kh.com.banking.account.application.dto.request.DepositRequest;
import kh.com.banking.account.application.dto.request.OpenAccountRequest;
import kh.com.banking.account.application.dto.request.WithdrawRequest;
import kh.com.banking.account.application.service.AccountService;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class AccountServiceApplicationTests {

    private static final String HISTORY_URL = "/api/v1/accounts/{accountId}/transactions";

    @Autowired
    private AccountService accountService;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/v1/accounts/health"))
            .andExpect(status().isOk());
    }

    @Test
    void openingAnAccountRequiresABearerToken() throws Exception {
        mvc.perform(post("/api/v1/accounts")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accountNumber\":\"AUTH-TEST\"}"))
            .andExpect(status().isUnauthorized());
    }

    @BeforeEach
    void configureTestToken() {
        when(jwtDecoder.decode("test-token")).thenReturn(Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .subject("test-user")
            .build());
    }

    @Test
    void authenticatedCallerCanOpenAnAccount() throws Exception {
        mvc.perform(post("/api/v1/accounts")
                .header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accountNumber\":\"AUTH-TEST\"}"))
            .andExpect(status().isCreated());
    }

    @Test
    void historyShowsOnlyTheRequestedAccountsTransactionsNewestFirst() throws Exception {
        UUID accountId = accountService.open(new OpenAccountRequest("HISTORY-ORDER")).id();
        UUID otherAccountId = accountService.open(new OpenAccountRequest("HISTORY-OTHER")).id();
        var deposit = accountService.deposit(accountId, new DepositRequest(new BigDecimal("100.00")));
        var withdrawal = accountService.withdraw(accountId, new WithdrawRequest(new BigDecimal("30.00")));
        accountService.deposit(otherAccountId, new DepositRequest(new BigDecimal("10.00")));

        mvc.perform(authenticatedHistory(accountId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(withdrawal.id().toString()))
            .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
            .andExpect(jsonPath("$[0].balanceAfter").value(70))
            .andExpect(jsonPath("$[1].id").value(deposit.id().toString()))
            .andExpect(jsonPath("$[1].type").value("DEPOSIT"));

        mvc.perform(authenticatedHistory(accountId).param("page", "1").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(deposit.id().toString()));
    }

    @Test
    void historyIsEmptyForAnAccountWithoutTransactions() throws Exception {
        UUID accountId = accountService.open(new OpenAccountRequest("HISTORY-EMPTY")).id();

        mvc.perform(authenticatedHistory(accountId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void historyReturnsNotFoundForAnUnknownAccount() throws Exception {
        mvc.perform(authenticatedHistory(UUID.randomUUID()))
            .andExpect(status().isNotFound());
    }

    @Test
    void historyRejectsInvalidPagination() throws Exception {
        mvc.perform(authenticatedHistory(UUID.randomUUID()).param("page", "-1"))
            .andExpect(status().isBadRequest());
        mvc.perform(authenticatedHistory(UUID.randomUUID()).param("size", "101"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void historyRequiresABearerToken() throws Exception {
        mvc.perform(get(HISTORY_URL, UUID.randomUUID()))
            .andExpect(status().isUnauthorized());
    }

    private MockHttpServletRequestBuilder authenticatedHistory(UUID accountId) {
        return get(HISTORY_URL, accountId).header(HttpHeaders.AUTHORIZATION, "Bearer test-token");
    }
}
