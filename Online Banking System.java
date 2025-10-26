// README.md
/*
Online Banking System (Java) - Advanced OOP Lab Project

Structure:
  src/com/bankapp/Main.java
  src/com/bankapp/Bank.java
  src/com/bankapp/BankDAO.java
  src/com/bankapp/models/Customer.java
  src/com/bankapp/models/Account.java
  src/com/bankapp/models/SavingsAccount.java
  src/com/bankapp/models/CurrentAccount.java
  src/com/bankapp/models/Transaction.java
  src/com/bankapp/exceptions/BankException.java
  src/com/bankapp/utils/Utils.java

Description:
  A console-based banking system demonstrating advanced OOP concepts:
  - Abstraction (Account is abstract)
  - Inheritance & Polymorphism (SavingsAccount, CurrentAccount)
  - Encapsulation (private fields + getters/setters)
  - Interfaces can be added (not used here to keep it concise)
  - Exception handling (custom BankException)
  - Persistence through Java serialization (BankDAO)

How to compile & run:
  From project root (contains src folder):
  javac -d out $(find src -name "*.java")
  java -cp out com.bankapp.Main

Notes:
  - Data saved to "bank.data" in working directory via serialization.
  - This is intended for educational/demo purposes only.
*/

// File: src/com/bankapp/Main.java
package com.bankapp;

import com.bankapp.models.*;
import com.bankapp.exceptions.BankException;
import com.bankapp.utils.Utils;

import java.util.Scanner;

public class Main {
    private static final String DATA_FILE = "bank.data";

    public static void main(String[] args) {
        Bank bank = BankDAO.load(DATA_FILE);
        if (bank == null) bank = new Bank("MyDemo Bank");

        Scanner sc = new Scanner(System.in);
        System.out.println("Welcome to - Online Banking System.java:53" + bank.getName());

        boolean running = true;
        while (running) {
            System.out.println("\n=== Main Menu === - Online Banking System.java:57");
            System.out.println("1. Create Customer & Account - Online Banking System.java:58");
            System.out.println("2. Login (by account number) - Online Banking System.java:59");
            System.out.println("3. List Accounts - Online Banking System.java:60");
            System.out.println("4. Save & Exit - Online Banking System.java:61");
            System.out.print("Choose: - Online Banking System.java:62");
            String choice = sc.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        Utils.createCustomerAndAccount(sc, bank);
                        break;
                    case "2":
                        Utils.loginMenu(sc, bank);
                        break;
                    case "3":
                        bank.listAllAccounts();
                        break;
                    case "4":
                        BankDAO.save(bank, DATA_FILE);
                        System.out.println("Data saved. Goodbye! - Online Banking System.java:78");
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid option, try again. - Online Banking System.java:82");
                }
            } catch (BankException ex) {
                System.out.println("Error: - Online Banking System.java:85" + ex.getMessage());
            } catch (Exception ex) {
                System.out.println("Unexpected error: - Online Banking System.java:87" + ex.getMessage());
                ex.printStackTrace();
            }
        }

        sc.close();
    }
}

// File: src/com/bankapp/Bank.java
package com.bankapp;

import com.bankapp.models.*;
import com.bankapp.exceptions.BankException;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class Bank implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private Map<Long, Account> accounts = new HashMap<>();
    private Map<Long, Customer> customers = new HashMap<>();
    private transient AtomicLong accountSequence = new AtomicLong(1000000L);
    private transient AtomicLong customerSequence = new AtomicLong(1000L);

    public Bank(String name) {
        this.name = name;
    }

    private void ensureSequences() {
        if (accountSequence == null) accountSequence = new AtomicLong(1000000L + accounts.size());
        if (customerSequence == null) customerSequence = new AtomicLong(1000L + customers.size());
    }

    public String getName() { return name; }

    public Customer createCustomer(String fullName, String address) {
        ensureSequences();
        long id = customerSequence.incrementAndGet();
        Customer c = new Customer(id, fullName, address);
        customers.put(id, c);
        return c;
    }

    public Account openAccount(long customerId, String type, double initialDeposit) throws BankException {
        ensureSequences();
        Customer c = customers.get(customerId);
        if (c == null) throw new BankException("Customer not found");

        long accNo = accountSequence.incrementAndGet();
        Account acc;
        if (type.equalsIgnoreCase("S")) {
            acc = new SavingsAccount(accNo, c, initialDeposit);
        } else if (type.equalsIgnoreCase("C")) {
            acc = new CurrentAccount(accNo, c, initialDeposit);
        } else {
            throw new BankException("Unknown account type");
        }
        accounts.put(accNo, acc);
        c.addAccount(acc);
        return acc;
    }

    public Account getAccount(long accountNumber) {
        return accounts.get(accountNumber);
    }

    public void transfer(long fromAcc, long toAcc, double amount) throws BankException {
        Account a1 = accounts.get(fromAcc);
        Account a2 = accounts.get(toAcc);
        if (a1 == null || a2 == null) throw new BankException("One of the accounts not found");
        a1.withdraw(amount);
        a2.deposit(amount);
        a1.addTransaction(new Transaction("Transfer Out", -amount, a1.getBalance()));
        a2.addTransaction(new Transaction("Transfer In", amount, a2.getBalance()));
    }

    public void listAllAccounts() {
        if (accounts.isEmpty()) {
            System.out.println("No accounts in the bank yet. - Online Banking System.java:169");
            return;
        }
        System.out.println("Accounts: - Online Banking System.java:172");
        accounts.values().forEach(a -> System.out.println(a.shortInfo()));
    }
}

// File: src/com/bankapp/BankDAO.java
package com.bankapp;

import java.io.*;

public class BankDAO {
    public static void save(Bank bank, String filename) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filename))) {
            oos.writeObject(bank);
        } catch (Exception e) {
            System.out.println("Failed to save bank data: - Online Banking System.java:187" + e.getMessage());
        }
    }

    public static Bank load(String filename) {
        File f = new File(filename);
        if (!f.exists()) return null;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Bank b = (Bank) ois.readObject();
            return b;
        } catch (Exception e) {
            System.out.println("Failed to load bank data: - Online Banking System.java:198" + e.getMessage());
            return null;
        }
    }
}

// File: src/com/bankapp/models/Customer.java
package com.bankapp.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Customer implements Serializable {
    private static final long serialVersionUID = 1L;

    private long customerId;
    private String name;
    private String address;
    private List<Account> accounts = new ArrayList<>();

    public Customer(long customerId, String name, String address) {
        this.customerId = customerId;
        this.name = name;
        this.address = address;
    }

    public long getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getAddress() { return address; }

    public void addAccount(Account a) { accounts.add(a); }
    public List<Account> getAccounts() { return accounts; }

    @Override
    public String toString() {
        return String.format("Customer[%d] %s (%s)", customerId, name, address);
    }
}

// File: src/com/bankapp/models/Account.java
package com.bankapp.models;

import com.bankapp.exceptions.BankException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public abstract class Account implements Serializable {
    private static final long serialVersionUID = 1L;

    protected long accountNumber;
    protected Customer owner;
    protected double balance;
    protected List<Transaction> transactions = new ArrayList<>();

    public Account(long accountNumber, Customer owner, double initialDeposit) {
        this.accountNumber = accountNumber;
        this.owner = owner;
        this.balance = initialDeposit;
        transactions.add(new Transaction("Opening Balance", initialDeposit, balance));
    }

    public long getAccountNumber() { return accountNumber; }
    public Customer getOwner() { return owner; }
    public double getBalance() { return balance; }

    public void deposit(double amount) throws BankException {
        if (amount <= 0) throw new BankException("Deposit amount must be positive");
        balance += amount;
        transactions.add(new Transaction("Deposit", amount, balance));
    }

    public void withdraw(double amount) throws BankException {
        if (amount <= 0) throw new BankException("Withdraw amount must be positive");
        if (!canWithdraw(amount)) throw new BankException("Insufficient funds or restrictions prevent withdrawal");
        balance -= amount;
        transactions.add(new Transaction("Withdraw", -amount, balance));
    }

    protected abstract boolean canWithdraw(double amount);

    public void addTransaction(Transaction t) { transactions.add(t); }

    public void printStatement() {
        System.out.println("\nAccount Statement for - Online Banking System.java:284" + accountNumber + " (Owner: " + owner.getName() + ")");
        System.out.println("Balance: - Online Banking System.java:285" + balance);
        System.out.println("Transactions: - Online Banking System.java:286");
        transactions.forEach(System.out::println);
    }

    public String shortInfo() {
        return String.format("Acc:%d | Owner:%s | Bal:%.2f | Type:%s", accountNumber, owner.getName(), balance, this.getClass().getSimpleName());
    }
}

// File: src/com/bankapp/models/SavingsAccount.java
package com.bankapp.models;

public class SavingsAccount extends Account {
    private static final long serialVersionUID = 1L;

    private double interestRate = 0.04; // 4% simple demo
    private double minimumBalance = 100.0;

    public SavingsAccount(long accountNumber, Customer owner, double initialDeposit) {
        super(accountNumber, owner, initialDeposit);
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return (balance - amount) >= minimumBalance;
    }

    public void applyInterest() {
        double interest = balance * interestRate;
        balance += interest;
        transactions.add(new Transaction("Interest", interest, balance));
    }
}

// File: src/com/bankapp/models/CurrentAccount.java
package com.bankapp.models;

public class CurrentAccount extends Account {
    private static final long serialVersionUID = 1L;

    private double overdraftLimit = 500.0;

    public CurrentAccount(long accountNumber, Customer owner, double initialDeposit) {
        super(accountNumber, owner, initialDeposit);
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return (balance + overdraftLimit) >= amount;
    }
}

// File: src/com/bankapp/models/Transaction.java
package com.bankapp.models;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String type;
    private double amount;
    private LocalDateTime timestamp;
    private double resultingBalance;

    public Transaction(String type, double amount, double resultingBalance) {
        this.type = type;
        this.amount = amount;
        this.resultingBalance = resultingBalance;
        this.timestamp = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %+.2f | Bal: %.2f", timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), type, amount, resultingBalance);
    }
}

// File: src/com/bankapp/exceptions/BankException.java
package com.bankapp.exceptions;

public class BankException extends Exception {
    public BankException(String message) { super(message); }
}

// File: src/com/bankapp/utils/Utils.java
package com.bankapp.utils;

import com.bankapp.Bank;
import com.bankapp.models.*;
import com.bankapp.exceptions.BankException;

import java.util.Scanner;

public class Utils {
    public static void createCustomerAndAccount(Scanner sc, Bank bank) {
        System.out.print("Customer full name: - Online Banking System.java:384");
        String name = sc.nextLine().trim();
        System.out.print("Customer address: - Online Banking System.java:386");
        String addr = sc.nextLine().trim();
        Customer c = bank.createCustomer(name, addr);
        System.out.println("Customer created: - Online Banking System.java:389" + c);

        System.out.print("Account type (S for Savings, C for Current): - Online Banking System.java:391");
        String type = sc.nextLine().trim();
        System.out.print("Initial deposit: - Online Banking System.java:393");
        double init = Double.parseDouble(sc.nextLine().trim());
        try {
            Account acc = bank.openAccount(c.getCustomerId(), type, init);
            System.out.println("Account opened: - Online Banking System.java:397" + acc.shortInfo());
        } catch (BankException e) {
            System.out.println("Failed to open account: - Online Banking System.java:399" + e.getMessage());
        }
    }

    public static void loginMenu(Scanner sc, Bank bank) {
        System.out.print("Enter account number: - Online Banking System.java:404");
        long accNo = Long.parseLong(sc.nextLine().trim());
        Account acc = bank.getAccount(accNo);
        if (acc == null) {
            System.out.println("Account not found - Online Banking System.java:408");
            return;
        }
        boolean logged = true;
        while (logged) {
            System.out.println("\n Account Menu for - Online Banking System.java:413" + acc.shortInfo());
            System.out.println("1. Deposit - Online Banking System.java:414");
            System.out.println("2. Withdraw - Online Banking System.java:415");
            System.out.println("3. Transfer - Online Banking System.java:416");
            System.out.println("4. Print Statement - Online Banking System.java:417");
            System.out.println("5. Apply Interest (Savings only) - Online Banking System.java:418");
            System.out.println("6. Back to Main Menu - Online Banking System.java:419");
            System.out.print("Choose: - Online Banking System.java:420");
            String ch = sc.nextLine().trim();
            try {
                switch (ch) {
                    case "1":
                        System.out.print("Amount to deposit: - Online Banking System.java:425");
                        double d = Double.parseDouble(sc.nextLine().trim());
                        acc.deposit(d);
                        System.out.println("Deposited. New balance: - Online Banking System.java:428" + acc.getBalance());
                        break;
                    case "2":
                        System.out.print("Amount to withdraw: - Online Banking System.java:431");
                        double w = Double.parseDouble(sc.nextLine().trim());
                        acc.withdraw(w);
                        System.out.println("Withdrawn. New balance: - Online Banking System.java:434" + acc.getBalance());
                        break;
                    case "3":
                        System.out.print("Destination account number: - Online Banking System.java:437");
                        long to = Long.parseLong(sc.nextLine().trim());
                        System.out.print("Amount to transfer: - Online Banking System.java:439");
                        double t = Double.parseDouble(sc.nextLine().trim());
                        bank.transfer(acc.getAccountNumber(), to, t);
                        System.out.println("Transfer successful. - Online Banking System.java:442");
                        break;
                    case "4":
                        acc.printStatement();
                        break;
                    case "5":
                        if (acc instanceof SavingsAccount) {
                            ((SavingsAccount) acc).applyInterest();
                            System.out.println("Interest applied. New balance: - Online Banking System.java:450" + acc.getBalance());
                        } else {
                            System.out.println("Not a savings account. - Online Banking System.java:452");
                        }
                        break;
                    case "6":
                        logged = false;
                        break;
                    default:
                        System.out.println("Invalid option. - Online Banking System.java:459");
                }
            } catch (BankException be) {
                System.out.println("Operation failed: - Online Banking System.java:462" + be.getMessage());
            } catch (NumberFormatException nfe) {
                System.out.println("Invalid number input. - Online Banking System.java:464");
            } catch (Exception ex) {
                System.out.println("Unexpected error: - Online Banking System.java:466" + ex.getMessage());
            }
        }
    }
}
