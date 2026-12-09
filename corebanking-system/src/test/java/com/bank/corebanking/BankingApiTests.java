package com.bank.corebanking;

import com.bank.corebanking.repository.AccountRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class BankingApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AccountRepository accounts;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void createAccount(String number, String balance) throws Exception {
        postJson("/accounts", """
                {"accountNumber": "%s", "accountType": "SAVINGS", "balance": %s}
                """.formatted(number, balance))
                .andExpect(status().isCreated());
    }

    private String money(String accountNumber, String amount) {
        return """
                {"accountNumber": "%s", "amount": %s}
                """.formatted(accountNumber, amount);
    }

    private String transfer(String from, String to, String amount) {
        return """
                {"fromAccount": "%s", "toAccount": "%s", "amount": %s}
                """.formatted(from, to, amount);
    }

    private BigDecimal balance(String accountNumber) {
        return accounts.findByAccountNumber(accountNumber).orElseThrow().getBalance();
    }

    @Test
    void depositWithdrawAndTransferUpdateBalancesAndLedger() throws Exception {
        createAccount("T-100", "100.00");
        createAccount("T-200", "0");

        postJson("/accounts/deposit", money("T-100", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("T-100"));
        postJson("/accounts/withdraw", money("T-100", "30")).andExpect(status().isOk());
        postJson("/transactions/transfer", transfer("T-100", "T-200", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("TRANSFER"));

        assertThat(balance("T-100")).isEqualByComparingTo("100.00");
        assertThat(balance("T-200")).isEqualByComparingTo("20.00");

        mvc.perform(get("/transactions").param("account", "T-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[1].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[2].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[3].type").value("OPENING_BALANCE"));
        // An account opened with a zero balance has no opening entry.
        mvc.perform(get("/transactions").param("account", "T-200"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/accounts/T-200")).andExpect(status().isOk());
    }

    @Test
    void overdrawingIsRejectedAndLeavesTheBalanceAlone() throws Exception {
        createAccount("T-300", "10");
        postJson("/accounts/withdraw", money("T-300", "25"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.title").value("Insufficient funds"));
        createAccount("T-301", "0");
        postJson("/transactions/transfer", transfer("T-300", "T-301", "10.01")).andExpect(status().is(422));
        assertThat(balance("T-300")).isEqualByComparingTo("10");
        assertThat(balance("T-301")).isEqualByComparingTo("0");
    }

    @Test
    void zeroOrNegativeAmountsAreRejected() throws Exception {
        createAccount("T-400", "100");
        createAccount("T-401", "100");
        postJson("/accounts/deposit", money("T-400", "-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
        // A negative transfer used to move money from the receiver to the sender.
        postJson("/transactions/transfer", transfer("T-400", "T-401", "-50")).andExpect(status().isBadRequest());
        postJson("/transactions/transfer", transfer("T-400", "T-401", "0")).andExpect(status().isBadRequest());
        assertThat(balance("T-400")).isEqualByComparingTo("100");
        assertThat(balance("T-401")).isEqualByComparingTo("100");
    }

    @Test
    void unknownAccountsAndWalletsReturn404() throws Exception {
        postJson("/accounts/deposit", money("NO-SUCH", "5")).andExpect(status().isNotFound());
        mvc.perform(get("/accounts/NO-SUCH")).andExpect(status().isNotFound());
        mvc.perform(get("/wallets/NO-SUCH")).andExpect(status().isNotFound());
        mvc.perform(get("/transactions").param("account", "NO-SUCH")).andExpect(status().isNotFound());
    }

    @Test
    void transferToTheSameAccountIsRejected() throws Exception {
        createAccount("T-500", "100");
        postJson("/transactions/transfer", transfer("T-500", "T-500", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid transfer"));
    }

    @Test
    void duplicateAccountNumberReturns409() throws Exception {
        createAccount("T-600", "1");
        postJson("/accounts", """
                {"accountNumber": "T-600", "accountType": "CURRENT", "balance": 1}
                """).andExpect(status().isConflict());
    }

    @Test
    void customerWithAccountsSerialisesWithoutRecursion() throws Exception {
        String body = postJson("/customers", """
                {"name": "Test Customer", "email": "test.customer@example.com", "phone": "000"}
                """).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");
        postJson("/accounts", """
                {"accountNumber": "T-700", "accountType": "SAVINGS", "balance": 5, "customer": {"id": %d}}
                """.formatted(id.longValue()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.name").value("Test Customer"));
        mvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accounts").doesNotExist());
    }

    @Test
    void openingBalanceIsRecordedInTheLedger() throws Exception {
        createAccount("T-800", "25.50");
        mvc.perform(get("/transactions").param("account", "T-800"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("OPENING_BALANCE"))
                .andExpect(jsonPath("$[0].destination").value("T-800"))
                .andExpect(jsonPath("$[0].amount", closeTo(25.5, 0.001), Double.class));
    }

    @Test
    void amountsWithMoreThanTwoDecimalsOrHugeExponentsAreRejected() throws Exception {
        createAccount("T-900", "100");
        createAccount("T-901", "0");
        postJson("/accounts/deposit", money("T-900", "1.005"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
        // Must be rejected before any arithmetic: expanding 1e999999 would take a million digits.
        postJson("/transactions/transfer", transfer("T-900", "T-901", "1e999999"))
                .andExpect(status().isBadRequest());
        postJson("/accounts", """
                {"accountNumber": "T-902", "accountType": "SAVINGS", "balance": 1.001}
                """).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.balance").exists());
        assertThat(balance("T-900")).isEqualByComparingTo("100");
        assertThat(balance("T-901")).isEqualByComparingTo("0");
    }

    @Test
    void createRequestsCannotOverwriteAnExistingAccount() throws Exception {
        createAccount("T-1000", "10");
        Long existingId = accounts.findByAccountNumber("T-1000").orElseThrow().getId();
        postJson("/accounts", """
                {"id": %d, "accountNumber": "T-1001", "accountType": "SAVINGS", "balance": 99}
                """.formatted(existingId)).andExpect(status().isCreated());
        assertThat(balance("T-1000")).isEqualByComparingTo("10");
        assertThat(balance("T-1001")).isEqualByComparingTo("99");
        assertThat(accounts.findByAccountNumber("T-1001").orElseThrow().getId()).isNotEqualTo(existingId);
    }

    @Test
    void overlongFieldsReturn400AndDuplicateEmailsReturn409() throws Exception {
        postJson("/accounts", """
                {"accountNumber": "%s", "accountType": "SAVINGS", "balance": 1}
                """.formatted("A".repeat(65)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.accountNumber").exists());
        String customer = """
                {"name": "Email Test", "email": "same.address@example.com"}
                """;
        postJson("/customers", customer).andExpect(status().isCreated());
        postJson("/customers", customer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));
    }
}
