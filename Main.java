import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {
    
    // Current logged-in account number (long is used since account numbers are BIGINT).
    private static long currentAccountNumber = -1; // Default is -1, which means no user logged in currently
    private static final Scanner scanner = new Scanner(System.in);

    // --- MAIN EXECUTION BLOCK ---
    
    public static void main(String[] args) {
        System.out.println("--- Welcome to the Simplified Java Bank System ---");
        
        // The main application loop
        while (true) {
            if (currentAccountNumber == -1) {
                showLoginMenu(); // Menu for login.
            } else {
                showMainMenu(); // Menu for logged-in users.
            }
        }
    }
    
    // --- USER INTERFACE HANDLERS ---

    private static void showLoginMenu() {
        System.out.println("\n[Login Menu]");
        System.out.print("Enter Account Number (0 to Exit): ");
        long accNum = scanner.nextLong();
        
        if (accNum == 0) {
            System.out.println("Thank you for using the Bank System. Goodbye!");
            System.exit(0);
        }
        
        System.out.print("Enter PIN: ");
        String pin = scanner.next();
        
        login(accNum, pin);
    }

    private static void showMainMenu() {
        System.out.println("\n[Main Menu] - Logged in as: " + currentAccountNumber);
        System.out.println("1. Check Balance");
        System.out.println("2. Deposit");
        System.out.println("3. Withdraw");
        System.out.println("4. Transfer");
        System.out.println("5. Logout");
        System.out.print("Choose an option: ");
        
        if (scanner.hasNextInt()) {
            int choice = scanner.nextInt();
            switch (choice) {
                case 1: checkBalance(); break;
                case 2: handleDeposit(); break;
                case 3: handleWithdraw(); break;
                case 4: handleTransfer(); break;
                case 5: logout(); break;
                default: System.out.println("Invalid choice. Please try again.");
            }
        } else {
            System.out.println("Invalid input. Please enter a number.");
            scanner.next(); // Consume invalid input
        }
    }
    
    private static void logout() {
        currentAccountNumber = -1; // Changed to -1 to indicate no user is logged in.
        System.out.println("Successfully logged out.");
    }
    
    // --- BANKING LOGIC (All JDBC code is here) ---

    /**
     * Attempts to log the user in by validating the account number and PIN.
     */
    private static void login(long accNum, String pin) {
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = DatabaseManager.getConnection();
            String sql = "SELECT pin FROM accounts WHERE account_number = ?";
            stmt = conn.prepareStatement(sql);
            stmt.setLong(1, accNum);
            rs = stmt.executeQuery();

            if (rs.next()) {
                String storedPin = rs.getString("pin");
                if (storedPin.equals(pin)) {
                    currentAccountNumber = accNum;
                    System.out.println("Login successful. Welcome, Account " + accNum + ".");
                } else {
                    System.out.println("Login failed: Invalid PIN.");
                }
            } else {
                System.out.println("Login failed: Account not found.");
            }
            
        } catch (SQLException e) {
            System.err.println("Database Error during login: " + e.getMessage());
        } finally {
            // CRITICAL: Close resources in reverse order (ResultSet, Statement, Connection)
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* ignored */ }
            try { if (stmt != null) stmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (conn != null) conn.close(); } catch (SQLException e) { /* ignored */ }
        }
    }

    /**
     * Fetches and displays the current account balance.
     */
    private static void checkBalance() {
        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = DatabaseManager.getConnection();
            String sql = "SELECT account_holder, balance FROM accounts WHERE account_number = ?";
            stmt = conn.prepareStatement(sql);
            stmt.setLong(1, currentAccountNumber);
            rs = stmt.executeQuery();

            if (rs.next()) {
                // We use the Account POJO just for a clean display of data
                Account account = new Account(
                    currentAccountNumber, 
                    rs.getString("account_holder"), 
                    rs.getDouble("balance") 
                );
                System.out.println("\n--- Balance Check ---");
                System.out.println(account.toString());
            }
        } catch (SQLException e) {
            System.err.println("Database Error during balance check: " + e.getMessage());
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* ignored */ }
            try { if (stmt != null) stmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (conn != null) conn.close(); } catch (SQLException e) { /* ignored */ }
        }
    }

    // --- DEPOSIT HANDLERS ---
    
    private static void handleDeposit() {
        System.out.print("Enter deposit amount: ");
        if (scanner.hasNextDouble()) {
            double amount = scanner.nextDouble();
            if (amount > 0) {
                deposit(amount);
            } else {
                System.out.println("Deposit amount must be positive.");
            }
        } else {
            System.out.println("Invalid input. Please enter a valid number.");
            scanner.next();
        }
    }

    /**
     * Performs the deposit operation and logs the transaction.
     */
    private static void deposit(double amount) {
        Connection conn = null;
        PreparedStatement updateStmt = null;
        PreparedStatement logStmt = null;

        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false); // Start transaction

            // 1. Update the account balance
            String updateSql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
            updateStmt = conn.prepareStatement(updateSql);
            updateStmt.setDouble(1, amount);
            updateStmt.setLong(2, currentAccountNumber);
            int rowsAffected = updateStmt.executeUpdate();

            // 2. Log the transaction
            if (rowsAffected > 0) {
                String logSql = "INSERT INTO transactions (account_number_source, type, status, amount) VALUES (?, ?, ?, ?)";
                logStmt = conn.prepareStatement(logSql);
                logStmt.setLong(1, currentAccountNumber);
                logStmt.setString(2, "DEPOSIT");
                logStmt.setString(3, "SUCCESS");
                logStmt.setDouble(4, amount);
                logStmt.executeUpdate();
                
                conn.commit(); // Commit if both successful
                System.out.printf("Deposit successful. $%.2f added to your account.\n", amount);
            } else {
                conn.rollback();
                System.out.println("Deposit failed. Account update unsuccessful.");
            }

        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback(); // Rollback on error
            } catch (SQLException rollbackEx) {
                System.err.println("Rollback failed: " + rollbackEx.getMessage());
            }
            System.err.println("Database Error during deposit: " + e.getMessage());
        } finally {
            try { if (logStmt != null) logStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (updateStmt != null) updateStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { 
                if (conn != null) {
                    conn.setAutoCommit(true); // Restore default
                    conn.close();
                } 
            } catch (SQLException e) { /* ignored */ }
        }
    }
    
    // --- WITHDRAW HANDLERS ---

    private static void handleWithdraw() {
        System.out.print("Enter withdrawal amount: ");
        if (scanner.hasNextDouble()) {
            double amount = scanner.nextDouble();
            if (amount > 0) {
                withdraw(amount);
            } else {
                System.out.println("Withdrawal amount must be positive.");
            }
        } else {
            System.out.println("Invalid input. Please enter a valid number.");
            scanner.next();
        }
    }
    
    /**
     * Performs the withdrawal operation, including a balance check and logging.
     */
    private static void withdraw(double amount) {
        Connection conn = null;
        PreparedStatement checkStmt = null;
        PreparedStatement updateStmt = null;
        PreparedStatement logStmt = null;
        ResultSet rs = null;
        
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false); // Start transaction

            // 1. Check current balance
            String checkSql = "SELECT balance FROM accounts WHERE account_number = ?";
            checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setLong(1, currentAccountNumber);
            rs = checkStmt.executeQuery();
            
            if (rs.next()) {
                double currentBalance = rs.getDouble("balance");
                if (currentBalance >= amount) {
                    // 2. Update the account balance (debit)
                    String updateSql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
                    updateStmt = conn.prepareStatement(updateSql);
                    updateStmt.setDouble(1, amount);
                    updateStmt.setLong(2, currentAccountNumber);
                    updateStmt.executeUpdate();

                    // 3. Log the transaction
                    String logSql = "INSERT INTO transactions (account_number_source, type, status, amount) VALUES (?, ?, ?, ?)";
                    logStmt = conn.prepareStatement(logSql);
                    logStmt.setLong(1, currentAccountNumber);
                    logStmt.setString(2, "WITHDRAW");
                    logStmt.setString(3, "SUCCESS");
                    logStmt.setDouble(4, amount);
                    logStmt.executeUpdate();

                    conn.commit();
                    System.out.printf("Withdrawal successful. $%.2f removed. Remaining balance: $%.2f\n", amount, (currentBalance - amount));
                } else {
                    conn.rollback();
                    System.out.println("Withdrawal failed: Insufficient funds.");
                    logTransactionStatus(currentAccountNumber, "WITHDRAW", "FAILED", amount, conn);
                }
            }
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException rollbackEx) { /* ignored */ }
            System.err.println("Database Error during withdrawal: " + e.getMessage());
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* ignored */ }
            try { if (checkStmt != null) checkStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (updateStmt != null) updateStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (logStmt != null) logStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { 
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                } 
            } catch (SQLException e) { /* ignored */ }
        }
    }
    
    // --- TRANSFER HANDLERS ---
    
    private static void handleTransfer() {
        System.out.print("Enter destination account number: ");
        long destAccNum = scanner.nextLong();
        System.out.print("Enter transfer amount: ");
        if (scanner.hasNextDouble()) {
            double amount = scanner.nextDouble();
            if (amount > 0) {
                transfer(destAccNum, amount);
            } else {
                System.out.println("Transfer amount must be positive.");
            }
        } else {
            System.out.println("Invalid input. Please enter a valid number.");
            scanner.next();
        }
    }

    /**
     * Performs the atomic transfer operation (debit source, credit destination).
     */
    private static void transfer(long destinationAccountNumber, double amount) {
        if (currentAccountNumber == destinationAccountNumber) {
            System.out.println("Transfer failed: Cannot transfer money to the same account.");
            return;
        }

        Connection conn = null;
        PreparedStatement checkSourceStmt = null;
        PreparedStatement updateSourceStmt = null;
        PreparedStatement updateDestStmt = null;
        PreparedStatement logStmt = null;
        ResultSet rs = null;
        
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false); // START TRANSACTION

            // 1. Check Source Account Balance
            String checkSourceSql = "SELECT balance FROM accounts WHERE account_number = ?";
            checkSourceStmt = conn.prepareStatement(checkSourceSql);
            checkSourceStmt.setLong(1, currentAccountNumber);
            rs = checkSourceStmt.executeQuery();
            
            if (rs.next()) {
                double sourceBalance = rs.getDouble("balance");
                if (sourceBalance < amount) {
                    conn.rollback();
                    System.out.println("Transfer failed: Insufficient funds in source account.");
                    logTransferStatus(currentAccountNumber, destinationAccountNumber, "TRANSFER", "FAILED", amount, conn);
                    return;
                }
            } else {
                // Should not happen if user is logged in, but check is good practice
                conn.rollback();
                System.out.println("Transfer failed: Source account not found.");
                return; 
            }

            // 2. Check Destination Account existence
            if (!accountExists(destinationAccountNumber, conn)) {
                 conn.rollback();
                 System.out.println("Transfer failed: Destination account does not exist.");
                 logTransferStatus(currentAccountNumber, destinationAccountNumber, "TRANSFER", "FAILED", amount, conn);
                 return;
            }
            
            // 3. DEBIT Source Account
            String updateSourceSql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
            updateSourceStmt = conn.prepareStatement(updateSourceSql);
            updateSourceStmt.setDouble(1, amount);
            updateSourceStmt.setLong(2, currentAccountNumber);
            updateSourceStmt.executeUpdate();

            // 4. CREDIT Destination Account
            String updateDestSql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
            updateDestStmt = conn.prepareStatement(updateDestSql);
            updateDestStmt.setDouble(1, amount);
            updateDestStmt.setLong(2, destinationAccountNumber);
            updateDestStmt.executeUpdate();

            // 5. Log the SUCCESSFUL transaction
            logTransferStatus(currentAccountNumber, destinationAccountNumber, "TRANSFER", "SUCCESS", amount, conn);

            conn.commit(); // COMMIT TRANSACTION
            System.out.printf("Transfer successful. $%.2f moved from %d to %d.\n", amount, currentAccountNumber, destinationAccountNumber);

        } catch (SQLException e) {
            // Rollback on any failure during the transaction
            try { if (conn != null) conn.rollback(); } catch (SQLException rollbackEx) { /* ignored */ }
            System.err.println("Database Error during transfer: " + e.getMessage());
            // Log FAILED transaction status
             try { if (conn != null) logTransferStatus(currentAccountNumber, destinationAccountNumber, "TRANSFER", "FAILED", amount, conn); } 
             catch (SQLException logEx) { System.err.println("Failed to log transfer failure: " + logEx.getMessage()); }
        } finally {
            // Close resources
            try { if (rs != null) rs.close(); } catch (SQLException e) { /* ignored */ }
            try { if (checkSourceStmt != null) checkSourceStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (updateSourceStmt != null) updateSourceStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (updateDestStmt != null) updateDestStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { if (logStmt != null) logStmt.close(); } catch (SQLException e) { /* ignored */ }
            try { 
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                } 
            } catch (SQLException e) { /* ignored */ }
        }
    }
    
    /**
     * Helper to log simple transactions (Deposit/Withdraw). Must be passed an open connection.
     */
    private static void logTransactionStatus(long sourceAcc, String type, String status, double amount, Connection conn) throws SQLException {
        logTransferStatus(sourceAcc, -1, type, status, amount, conn);
    }

    /**
     * Helper to log complex transactions (Transfer). Must be passed an open connection.
     */
    private static void logTransferStatus(long sourceAcc, long destAcc, String type, String status, double amount, Connection conn) throws SQLException {
        String logSql = "INSERT INTO transactions (account_number_source, account_number_destination, type, status, amount) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement logStmt = conn.prepareStatement(logSql)) {
            logStmt.setLong(1, sourceAcc);
            
            // Handle optional destination account (null for Deposit/Withdraw)
            if (destAcc > 0) {
                logStmt.setLong(2, destAcc);
            } else {
                logStmt.setNull(2, java.sql.Types.BIGINT);
            }
            
            logStmt.setString(3, type);
            logStmt.setString(4, status);
            logStmt.setDouble(5, amount);
            logStmt.executeUpdate();
            
            // If the transaction failed, we commit the *log* entry separately
            if (status.equals("FAILED") && !conn.getAutoCommit()) {
                 conn.commit(); 
            }
        }
    }

    /**
     * Helper method to check if an account exists. Must be passed an open connection.
     */
    private static boolean accountExists(long accountNumber, Connection conn) throws SQLException {
        String sql = "SELECT 1 FROM accounts WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, accountNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}

// Will add an admin interface to create/delete and view accounts in future versions.