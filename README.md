# Java Banking System

A simple command-line banking system written in Java using MySQL for data storage. This project demonstrates basic account management, transactions, and secure database access.

## Features
- User login with account number and PIN
- Check account balance
- Deposit and withdraw funds
- Transfer money between accounts
- Transaction logging
- MySQL database integration (JDBC)

## Prerequisites
- Java 8 or higher
- MySQL server
- MySQL JDBC driver (included in `lib/`)

## Setup

### 1. Database Setup
1. Start your MySQL server.
2. Run the provided SQL script to set up the database and tables:
   ```sh
   mysql -u root -p < setup_db.sql
   ```
   (You may need to adjust the username or password.)

### 2. Configure Environment Variable
Set your MySQL password as an environment variable for security:
```sh
export MYSQL_PASSWORD='your_mysql_password'
```

### 3. Compile the Project
```sh
javac -cp .:lib/mysql-connector-j-9.4.0.jar *.java
```

### 4. Run the Application
```sh
java -cp .:lib/mysql-connector-j-9.4.0.jar Main
```

## Project Structure
- `Main.java` — Main application logic and user interface
- `Account.java` — Account data model
- `DatabaseManager.java` — Handles database connections
- `setup_db.sql` — SQL script to set up the database schema
- `lib/` — Contains the MySQL JDBC driver

## Security Notes
- **Never commit your actual database password.** Use environment variables as shown above.
- The `.gitignore` file excludes compiled classes and sensitive files.

## License
This project is for educational purposes. Feel free to use and modify it.
