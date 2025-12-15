package skypay.ma.technicaltest.banking;

public interface AccountService {
    void deposit(int amount);
    void withdraw(int amount);
    void printStatement();
}
