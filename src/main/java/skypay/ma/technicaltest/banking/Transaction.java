package skypay.ma.technicaltest.banking;

import java.time.LocalDate;

public record Transaction(LocalDate date, int amount) {
}