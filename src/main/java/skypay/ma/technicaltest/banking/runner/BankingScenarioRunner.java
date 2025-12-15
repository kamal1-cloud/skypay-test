package skypay.ma.technicaltest.banking.runner;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import skypay.ma.technicaltest.banking.Account;
import skypay.ma.technicaltest.common.DateService;

import java.time.LocalDate;

@Profile("banking")
@Component
public class BankingScenarioRunner implements CommandLineRunner {

    @Override
    public void run(String... args) {
        System.out.println("========== RUNNING BANKING TEST ==========");

        MockDateService mockDate = new MockDateService();
        Account account = new Account(mockDate);

        mockDate.setDate(LocalDate.of(2012, 1, 10));
        account.deposit(1000);

        mockDate.setDate(LocalDate.of(2012, 1, 13));
        account.deposit(2000);

        mockDate.setDate(LocalDate.of(2012, 1, 14));
        account.withdraw(500);

        account.printStatement();
        System.out.println("==========================================\n");
    }

    static class MockDateService implements DateService {
        private LocalDate date;
        public void setDate(LocalDate date) { this.date = date; }
        @Override
        public LocalDate today() { return date; }
    }
}
