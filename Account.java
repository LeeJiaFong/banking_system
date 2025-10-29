// Used to represent a bank account in the check balance functionality.
public class Account {
    private final long accountNumber;
    private final String accountHolder;
    private final double balance; 

    public Account(long accountNumber, String accountHolder, double balance) {
        this.accountNumber = accountNumber;
        this.accountHolder = accountHolder;
        this.balance = balance;
    }

    public long getAccountNumber() { 
        return accountNumber; 
    }
    
    public String getAccountHolder() { 
        return accountHolder; 
    }
    
    public double getBalance() { 
        return balance; 
    }

    @Override // For easy printing of account details.
    public String toString() { 
        return String.format("Account [No: %d, Holder: %s, Balance: $%.2f]",
                             accountNumber, accountHolder, balance);
    }
}