package dao;

import database.DatabaseConnection;
import model.BranchFinancialReport;
import model.MonthlyFinancialSummary;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportDAO {

    // Retrieve financial reports for all branches
    public ArrayList<BranchFinancialReport> getBranchFinancialReports() {

        ArrayList<BranchFinancialReport> reports = new ArrayList<>();

        String sql = "SELECT hb.BranchID, hb.BranchName, " +
                "COALESCE((SELECT SUM(e.Amount) FROM Expense e " +
                "WHERE e.BranchID = hb.BranchID AND e.TransactionType = 'Income'" +
                "), 0) AS TotalRevenue, " +
                "COALESCE((SELECT SUM(e.Amount) FROM Expense e " +
                "WHERE e.BranchID = hb.BranchID AND e.TransactionType = 'Expense'" +
                "), 0) AS TotalExpenses " +
                "FROM hubBranch hb " +
                "ORDER BY hb.BranchID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                BranchFinancialReport report =
                        new BranchFinancialReport(
                                result.getInt("BranchID"),
                                result.getString("BranchName"),
                                result.getBigDecimal("TotalRevenue"),
                                result.getBigDecimal("TotalExpenses")
                        );

                reports.add(report);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return reports;
    }

    public MonthlyFinancialSummary getMonthlyFinancialSummary(int month, int year) {

        String sql = "SELECT COALESCE(SUM(CASE WHEN TransactionType = 'Income' " +
                "THEN Amount ELSE 0 END), 0) AS TotalIncome, " +
                "COALESCE(SUM(CASE WHEN TransactionType = 'Expense' " +
                "THEN Amount ELSE 0 END), 0) AS TotalExpenses " +
                "FROM Expense WHERE MONTH(ExpenseDate) = ? " +
                "AND YEAR(ExpenseDate) = ?";

        try (Connection connection = DatabaseConnection.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, month);
            statement.setInt(2, year);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return new MonthlyFinancialSummary(
                            month,
                            year,
                            result.getBigDecimal("TotalIncome"),
                            result.getBigDecimal("TotalExpenses")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return new MonthlyFinancialSummary(month, year, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public MonthlyFinancialSummary getBranchMonthlyFinancialSummary(int branchID, int month, int year) {

        String sql = "SELECT COALESCE(SUM(CASE WHEN TransactionType = 'Income' " +
                "THEN Amount ELSE 0 END), 0) AS TotalIncome, " +
                "COALESCE(SUM(CASE WHEN TransactionType = 'Expense' " +
                "THEN Amount ELSE 0 END), 0) AS TotalExpenses " +
                "FROM Expense " +
                "WHERE BranchID = ? AND MONTH(ExpenseDate) = ? AND YEAR(ExpenseDate) = ?";

        try (Connection connection = DatabaseConnection.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, branchID);
            statement.setInt(2, month);
            statement.setInt(3, year);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return new MonthlyFinancialSummary(
                            month, year,
                            result.getBigDecimal("TotalIncome"),
                            result.getBigDecimal("TotalExpenses")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return new MonthlyFinancialSummary(month, year, BigDecimal.ZERO, BigDecimal.ZERO);
    }


    public Map<String, Object> getReservationReport(
            Date startDate, Date endDate) {

        Map<String, Object> report = new HashMap<>();
        ArrayList<Map<String, Object>> reservations = new ArrayList<>();

        String summarySQL =
                "SELECT COUNT(*) AS TotalRecords, " +
                        "SUM(CASE WHEN BookingStatus = 'Completed' THEN 1 ELSE 0 END) AS Completed, " +
                        "SUM(CASE WHEN BookingStatus = 'Pending' THEN 1 ELSE 0 END) AS Pending, " +
                        "COALESCE(SUM(CASE WHEN PaymentStatus = 'Paid' THEN TotalPrice ELSE 0 END), 0) AS TotalAmount " +
                        "FROM Reservation WHERE BookingDate BETWEEN ? AND ?";

        String detailsSQL =
                "SELECT BookingID, CustomerID, BookingDate, " +
                        "BookingStatus, PaymentStatus, TotalPrice " +
                        "FROM Reservation " +
                        "WHERE BookingDate BETWEEN ? AND ? " +
                        "ORDER BY BookingDate DESC, BookingID DESC";

        try (Connection connection = DatabaseConnection.getConnection()) {

            // Summary
            try (PreparedStatement statement =
                         connection.prepareStatement(summarySQL)) {

                statement.setDate(1, startDate);
                statement.setDate(2, endDate);

                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        report.put("totalRecords", result.getInt("TotalRecords"));
                        report.put("completed", result.getInt("Completed"));
                        report.put("pending", result.getInt("Pending"));
                        report.put("totalAmount", result.getBigDecimal("TotalAmount"));
                    }
                }
            }

            // Reservation details
            try (PreparedStatement statement =
                         connection.prepareStatement(detailsSQL)) {

                statement.setDate(1, startDate);
                statement.setDate(2, endDate);

                try (ResultSet result = statement.executeQuery()) {

                    while (result.next()) {

                        Map<String, Object> reservation = new HashMap<>();

                        reservation.put("bookingID", result.getInt("BookingID"));
                        reservation.put("customerID", result.getInt("CustomerID"));
                        reservation.put("bookingDate", result.getDate("BookingDate").toString());
                        reservation.put("status", result.getString("BookingStatus"));
                        reservation.put("paymentStatus", result.getString("PaymentStatus"));
                        reservation.put("totalPrice", result.getBigDecimal("TotalPrice"));

                        reservations.add(reservation);
                    }
                }
            }

            report.put("reservations", reservations);

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return report;
    }


    public Map<String, Object> getRevenueReport(
            Date startDate, Date endDate) {

        Map<String, Object> report = new HashMap<>();
        List<Map<String, Object>> transactions = new ArrayList<>();

        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpenses = BigDecimal.ZERO;

        String summarySQL =
                "SELECT " +
                        "COALESCE(SUM(CASE WHEN TransactionType = 'Income' " +
                        "THEN Amount ELSE 0 END), 0) AS TotalIncome, " +
                        "COALESCE(SUM(CASE WHEN TransactionType = 'Expense' " +
                        "THEN Amount ELSE 0 END), 0) AS TotalExpenses " +
                        "FROM Expense " +
                        "WHERE ExpenseDate BETWEEN ? AND ?";

        String detailSQL =
                "SELECT ExpenseID, CustomerID, BranchID, BookingID, " +
                        "TransactionType, ExpenseType, ExpenseDate, Amount, Description " +
                        "FROM Expense " +
                        "WHERE ExpenseDate BETWEEN ? AND ? " +
                        "ORDER BY ExpenseDate DESC, ExpenseID DESC";

        try (Connection connection = DatabaseConnection.getConnection()) {

            // Calculate total income and expenses
            try (PreparedStatement statement =
                         connection.prepareStatement(summarySQL)) {

                statement.setDate(1, startDate);
                statement.setDate(2, endDate);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        totalIncome = result.getBigDecimal("TotalIncome");
                        totalExpenses = result.getBigDecimal("TotalExpenses");
                    }
                }
            }

            // Retrieve individual financial transactions
            try (PreparedStatement statement =
                         connection.prepareStatement(detailSQL)) {

                statement.setDate(1, startDate);
                statement.setDate(2, endDate);

                try (ResultSet result = statement.executeQuery()) {

                    while (result.next()) {

                        Map<String, Object> transaction = new HashMap<>();

                        transaction.put("expenseID", result.getInt("ExpenseID"));
                        transaction.put("customerID", result.getObject("CustomerID"));
                        transaction.put("branchID", result.getInt("BranchID"));
                        transaction.put("bookingID", result.getObject("BookingID"));
                        transaction.put("transactionType",
                                result.getString("TransactionType"));
                        transaction.put("expenseType",
                                result.getString("ExpenseType"));
                        transaction.put("expenseDate",
                                result.getDate("ExpenseDate").toString());
                        transaction.put("amount",
                                result.getBigDecimal("Amount"));
                        transaction.put("description",
                                result.getString("Description"));

                        transactions.add(transaction);
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        BigDecimal netIncome = totalIncome.subtract(totalExpenses);

        report.put("totalIncome", totalIncome);
        report.put("totalExpenses", totalExpenses);
        report.put("netIncome", netIncome);
        report.put("totalRecords", transactions.size());
        report.put("transactions", transactions);

        return report;
    }

}