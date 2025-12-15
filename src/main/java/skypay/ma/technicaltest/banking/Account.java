package skypay.ma.technicaltest.banking;

import skypay.ma.technicaltest.common.DateService;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Account implements AccountService {


    private final List<Transaction> transactions = new ArrayList<>();

    private final DateService dateService;

    public Account(DateService dateService) {
        this.dateService = dateService;
    }

    @Override
    public void deposit(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        transactions.add(new Transaction(dateService.today(), amount));
    }

    @Override
    public void withdraw(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        transactions.add(new Transaction(dateService.today(), -amount));
    }

    @Override
    public void printStatement() {
        System.out.println("Date       || Amount || Balance");

        int runningBalance = 0;
        List<String> printLines = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        for (Transaction t : transactions) {
            runningBalance += t.amount();

            String line = String.format("%s || %d || %d",
                    t.date().format(formatter),
                    t.amount(),
                    runningBalance
            );
            printLines.add(line);
        }

        Collections.reverse(printLines);

        for (String line : printLines) {
            System.out.println(line);
        }
    }
}