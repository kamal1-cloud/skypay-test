package skypay.ma.technicaltest.banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import skypay.ma.technicaltest.common.DateService;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream out;

    private static String normalize(String s) {
        return s.replace("\r\n", "\n").trim();
    }

    static class MockDateService implements DateService {
        private LocalDate date;

        @Override
        public LocalDate today() {
            return date;
        }

        void setDate(LocalDate date) {
            this.date = date;
        }
    }

    @BeforeEach
    void setUp() {
        out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    @Test
    void printStatement_shouldMatchScenarioAndOrderNewestFirst() {
        MockDateService mockDate = new MockDateService();
        Account account = new Account(mockDate);

        mockDate.setDate(LocalDate.of(2012, 1, 10));
        account.deposit(1000);

        mockDate.setDate(LocalDate.of(2012, 1, 13));
        account.deposit(2000);

        mockDate.setDate(LocalDate.of(2012, 1, 14));
        account.withdraw(500);

        account.printStatement();

        String actual = normalize(out.toString());

        // Expected (newest first). Balances:
        // 10/01: 1000
        // 13/01: 3000
        // 14/01: 2500
        String expected = String.join("\n",
                "Date       || Amount || Balance",
                "14/01/2012 || -500 || 2500",
                "13/01/2012 || 2000 || 3000",
                "10/01/2012 || 1000 || 1000"
        );

        assertEquals(expected, actual);
    }

    @Test
    void deposit_shouldRejectZeroOrNegative() {
        MockDateService mockDate = new MockDateService();
        Account account = new Account(mockDate);
        mockDate.setDate(LocalDate.of(2012, 1, 10));

        assertThrows(IllegalArgumentException.class, () -> account.deposit(0));
        assertThrows(IllegalArgumentException.class, () -> account.deposit(-1));
    }

    @Test
    void withdraw_shouldRejectZeroOrNegative() {
        MockDateService mockDate = new MockDateService();
        Account account = new Account(mockDate);
        mockDate.setDate(LocalDate.of(2012, 1, 10));

        assertThrows(IllegalArgumentException.class, () -> account.withdraw(0));
        assertThrows(IllegalArgumentException.class, () -> account.withdraw(-10));
    }
}