import java.sql.*;
import java.util.*;

public class BankUI {
    private Scanner scanner;
    private Connection connection;
    public final boolean isReady;
    public BankUI(String url, String name, String password) {
        try {
            connection = DriverManager.getConnection(url, name, password);
            scanner = new Scanner(System.in);
        } catch (SQLException e) {
            System.out.println("Couldn't connect to SQL database: " + e.getMessage());
            connection = null;
            scanner = null;
        }
        isReady = connection != null;
    }
    public void run() {
        boolean run = true;
        do {
            System.out.println("--- Bank Account Manager ---");
            System.out.println("0) Exit");
            System.out.println("1) Create an account");
            System.out.println("2) Deposit funds");
            System.out.println("3) Withdraw funds");
            System.out.println("4) Transfer funds");
            switch (getValue("Choice").charAt(0)) {
                case '0' -> run = false;
                case '1' -> createAccount();
                case '2' -> depositFunds();
                case '3' -> withdrawFunds();
                case '4' -> transferFunds();
                default -> System.out.println("Invalid option!");
            }
        } while (run);
        try {
            if(scanner != null) scanner.close();
            if(connection != null) connection.close();
        } catch (SQLException e) {
            System.out.println("Couldn't close SQL connection: " + e.getMessage());
        }
    }

    private void transferFunds() {
        try(PreparedStatement balanceStatement = connection.prepareStatement("SELECT balance FROM accounts WHERE id = ?");
            PreparedStatement statement = connection.prepareStatement("UPDATE accounts SET balance = ? WHERE id = ?")) {            connection.setAutoCommit(false);
            int sourceID = (int) getDouble("Source Account ID");
            int targetID = (int) getDouble("Target Account ID");
            double amount = getDouble("Amount to transfer");


            balanceStatement.setInt(1, sourceID);
            ResultSet set = balanceStatement.executeQuery();
            if(!set.next()) throw new SQLException("Source account not found!");

            double balance = set.getInt("balance");
            if(balance < amount) throw new SQLException("Cannot transfer " + amount + "! Current balance: " + balance);

            statement.setDouble(1, balance-amount);
            statement.setInt(2, sourceID);
            int rows = statement.executeUpdate();
            if(rows < 1) throw new SQLException("Balance wasn't updated on the source account!");

            balanceStatement.setInt(1, targetID);
            set = balanceStatement.executeQuery();
            if(!set.next()) throw new SQLException("Target account not found!");
            balance = set.getInt("balance");

            statement.setDouble(1, balance+amount);
            statement.setInt(2, targetID);
            rows = statement.executeUpdate();
            if(rows < 1) throw new SQLException("Balance wasn't updated on the target account!");
            else {
                connection.commit();
                System.out.println("Transferred funds successfully!");
            }
        } catch (SQLException e) {
            System.out.println("An error occurred when transferring funds: " + e.getMessage());
            try {
                connection.rollback();
            } catch (SQLException ex) {
                System.out.println("Couldn't roll back! " + ex.getMessage());
            }
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ex) {
                System.out.println("Couldn't stop transaction! " + ex.getMessage());
            }
        }
    }

    private void depositFunds() {
        try(PreparedStatement statement = connection.prepareStatement("UPDATE accounts SET balance = balance + ? WHERE id = ?")) {
            int id = (int) getDouble("Account ID");
            double amount = getDouble("Amount to deposit");
            statement.setDouble(1, amount);
            statement.setInt(2, id);
            int rows = statement.executeUpdate();
            if(rows > 0) System.out.println("Balance updated successfully!");
            else System.out.println("Balance wasn't updated. Does the account exist?");
        } catch (SQLException e) {
            System.out.println("An error occurred when processing funds: " + e.getMessage());
        }
    }
    private void withdrawFunds() {
        try(PreparedStatement balanceStatement = connection.prepareStatement("SELECT balance FROM accounts WHERE id = ?");
            PreparedStatement statement = connection.prepareStatement("UPDATE accounts SET balance = ? WHERE id = ?")) {
            connection.setAutoCommit(false);
            int id = (int) getDouble("Account ID");
            double amount = getDouble("Amount to withdraw");
                balanceStatement.setInt(1, id);

                ResultSet set = balanceStatement.executeQuery();
                if(!set.next()) throw new SQLException("Account not found!");
                double balance = set.getInt("balance");
                if(balance < amount) throw new SQLException("Cannot withdraw " + amount + "! Current balance: " + balance);

                statement.setDouble(1, balance-amount);
                statement.setInt(2, id);
                int rows = statement.executeUpdate();
                if(rows > 0) {
                    connection.commit();
                    System.out.println("Balance updated successfully!");
                } else throw new SQLException("Balance wasn't updated");
        } catch (SQLException e) {
            System.out.println("An error occurred when processing funds: " + e.getMessage());
            try {
                connection.rollback();
            } catch (SQLException ex) {
                System.out.println("Couldn't roll back! " + ex.getMessage());
            }
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ex) {
                System.out.println("Couldn't stop transaction! " + ex.getMessage());
            }
        }
    }

    private void createAccount() {
        try(PreparedStatement ps = connection.prepareStatement("INSERT INTO accounts(owner) VALUES (?)")) {
            ps.setString(1, getValue("Full Name"));
            int rows = ps.executeUpdate();
            if(rows > 0) System.out.println("Account created successfully!");
            else System.out.println("Your account couldn't be created.");
        } catch (SQLException e) {
            System.out.println("Couldn't create an account: " + e.getMessage());
        }
    }

    private double getDouble(String msg) {
        double n;
        while (true) {
            try {
                n = Double.parseDouble(getValue(msg));
                if(n <= 0) System.out.println("Must be a positive number!");
                else break;
            } catch (NumberFormatException e) {
                System.out.println("Please input a valid number!");
            }
        }
        return n;
    }
    private String getValue(String msg) {
        String s;
        while (true) {
            System.out.print(msg + ": ");
            s = scanner.nextLine().trim();
            if(s.isEmpty()) System.out.println("Please enter a valid value!");
            else break;
        }
        return s;
    }
}
