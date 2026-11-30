
package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.sql.Date;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDAO {

    private static final int ITERATIONS = 120000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private String hashPassword(String password) throws Exception {

        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                ITERATIONS,
                KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return ITERATIONS + ":"
                    + Base64.getEncoder().encodeToString(salt) + ":"
                    + Base64.getEncoder().encodeToString(hash);

        } finally {
            spec.clearPassword();
        }
    }

    private boolean verifyPassword(
            String password, String storedHash) throws Exception {

        String[] parts = storedHash.split(":");

        if (parts.length != 3) {
            return false;
        }

        int iterations = Integer.parseInt(parts[0]);

        byte[] salt = Base64.getDecoder().decode(parts[1]);
        byte[] expectedHash = Base64.getDecoder().decode(parts[2]);

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                iterations,
                expectedHash.length * 8
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] actualHash =
                    factory.generateSecret(spec).getEncoded();

            return MessageDigest.isEqual(expectedHash, actualHash);

        } finally {
            spec.clearPassword();
        }
    }

    public boolean authenticateAdmin(String username, String password) {

        String sql = "SELECT PasswordHash FROM Admin " +
                "WHERE Username = ? AND IsActive = TRUE";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    String storedHash = result.getString("PasswordHash");

                    return storedHash != null &&
                            verifyPassword(password, storedHash);
                }
            }

        } catch (Exception e) {
            System.out.println(
                    "Error authenticating admin: " + e.getMessage()
            );
        }

        return false;
    }

    public boolean createAdmin(
            String username,
            String password,
            String fullName,
            String email) {

        if (username == null || username.isBlank() ||
                password == null || password.length() < 8 ||
                fullName == null || fullName.isBlank() ||
                email == null || email.isBlank()) {
            return false;
        }

        String sql = "INSERT INTO Admin " +
                "(Username, PasswordHash, FullName, Email) " +
                "VALUES (?, ?, ?, ?)";

        try {
            String passwordHash = hashPassword(password);

            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, username);
                statement.setString(2, passwordHash);
                statement.setString(3, fullName);
                statement.setString(4, email);

                return statement.executeUpdate() == 1;
            }

        } catch (Exception e) {
            System.out.println("Error creating admin: " + e.getMessage());
        }

        return false;
    }

    public Map<String, Object> getDashboardSummary() {

        Map<String, Object> summary = new HashMap<>();

        String[] queries = {
                "SELECT COUNT(*) FROM Reservation",
                "SELECT COUNT(*) FROM Customer",
                "SELECT COUNT(*) FROM StudySpace WHERE SpaceStatus = 'Available'",
                "SELECT COALESCE(SUM(TotalPrice), 0) FROM Reservation WHERE PaymentStatus = 'Paid'"
        };

        String[] keys = {
                "totalReservations",
                "totalCustomers",
                "availableSpaces",
                "totalRevenue"
        };

        try (Connection connection = DatabaseConnection.getConnection()) {

            for (int i = 0; i < queries.length; i++) {

                try (PreparedStatement statement =
                             connection.prepareStatement(queries[i]);
                     ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        summary.put(keys[i], result.getDouble(1));
                    }
                }
            }

        } catch (Exception e) {
            System.out.println("Error loading dashboard summary: " + e.getMessage());
        }

        return summary;
    }


    public List<Map<String, Object>> getRecentReservations() {

        List<Map<String, Object>> reservations = new ArrayList<>();

        String sql =
                "SELECT BookingID, CustomerID, BookingDate, BookingStatus " +
                        "FROM Reservation " +
                        "ORDER BY BookingID DESC LIMIT 5";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                Map<String, Object> reservation = new HashMap<>();

                reservation.put("bookingID", result.getInt("BookingID"));
                reservation.put("customerID", result.getInt("CustomerID"));

                Date bookingDate = result.getDate("BookingDate");
                reservation.put("bookingDate",
                        bookingDate != null ? bookingDate.toString() : "");

                reservation.put("status", result.getString("BookingStatus"));

                reservations.add(reservation);
            }

        } catch (Exception e) {
            System.out.println("Error loading recent reservations: " + e.getMessage());
        }

        return reservations;
    }
}
