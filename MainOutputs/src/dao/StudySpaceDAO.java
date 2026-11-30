package dao;

import database.DatabaseConnection;
import model.StudySpace;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.sql.Statement;

public class StudySpaceDAO {

    public ArrayList<StudySpace> getAllStudySpaces() {

        ArrayList<StudySpace> spaces = new ArrayList<>();

        String sql =
                "SELECT s.SpaceID, b.BranchName, s.SpaceType, " +
                        "s.Capacity, s.HourlyRate, s.SpaceStatus " +
                        "FROM StudySpace s " +
                        "JOIN HubBranch b ON s.BranchID = b.BranchID " +
                        "ORDER BY s.SpaceID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                StudySpace space = new StudySpace(
                        result.getInt("SpaceID"),
                        result.getString("BranchName"),
                        result.getString("SpaceType"),
                        result.getInt("Capacity"),
                        result.getDouble("HourlyRate"),
                        result.getString("SpaceStatus")
                );

                spaces.add(space);
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving study spaces: "
                    + e.getMessage());
        }

        return spaces;
    }

    public BigDecimal getHourlyRate(int spaceID, boolean isStudent) {

        String sql = "SELECT HourlyRate, DiscountPercent " +
                "FROM StudySpace WHERE SpaceID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    BigDecimal hourlyRate =
                            result.getBigDecimal("HourlyRate");

                    BigDecimal discountPercent =
                            result.getBigDecimal("DiscountPercent");

                    // Only students receive the discount
                    if (isStudent && discountPercent != null) {
                        hourlyRate = hourlyRate.multiply(
                                BigDecimal.ONE.subtract(
                                        discountPercent.divide(
                                                new BigDecimal("100"),
                                                4,
                                                RoundingMode.HALF_UP
                                        )
                                )
                        );
                    }

                    return hourlyRate.setScale(2, RoundingMode.HALF_UP);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving hourly rate: " + e.getMessage());
        }

        return null;
    }

    public boolean studySpaceExists(int spaceID) {

        String sql = "SELECT 1 FROM StudySpace WHERE SpaceID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            System.out.println("Error checking study space: " + e.getMessage());
            return false;
        }
    }

    public boolean isSpaceBookable(int spaceID) {

        String sql = "SELECT SpaceStatus FROM StudySpace WHERE SpaceID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String status = result.getString("SpaceStatus");
                    return "Available".equalsIgnoreCase(status);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error checking space status: " + e.getMessage());
        }

        return false;
    }

    public boolean updateSpaceStatus(int spaceID, String status) {

        String[] validStatuses = {"Available", "Occupied", "Under Maintenance"};

        boolean valid = false;

        for (String validStatus : validStatuses) {
            if (validStatus.equalsIgnoreCase(status)) {
                status = validStatus;
                valid = true;
                break;
            }
        }

        String sql = "UPDATE StudySpace SET SpaceStatus = ? WHERE SpaceID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setInt(2, spaceID);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println("Study space status updated");
                return true;
            }

            System.out.println("Study space not found");

        } catch (SQLException e) {
            System.out.println("Error updating study space status: " + e.getMessage());
        }

        return false;
    }

    public boolean releaseSpace(int spaceID) {

        String sql = "UPDATE StudySpace " +
                "SET SpaceStatus = 'Available' " +
                "WHERE SpaceID = ? " +
                "AND SpaceStatus = 'Occupied' " +
                "AND NOT EXISTS (" +
                "SELECT 1 FROM Reservation " +
                "WHERE SpaceID = ? " +
                "AND BookingStatus = 'CheckedIn')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);
            statement.setInt(2, spaceID);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println("Study space is now available.");
                return true;
            }

            System.out.println("Study space remains occupied or is not currently occupied.");
            return false;

        } catch (SQLException e) {
            System.out.println("Error releasing study space: " + e.getMessage());
        }

        return false;
    }

    public int getBranchIDBySpaceID(int spaceID) {

        String sql = "SELECT BranchID FROM StudySpace WHERE SpaceID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getInt("BranchID");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return -1;
    }

    public ArrayList<StudySpace> getStudySpacesByBranch(int branchID) {

        ArrayList<StudySpace> spaces = new ArrayList<>();

        String sql =
                "SELECT s.SpaceID, b.BranchName, s.SpaceType, " +
                        "s.Capacity, s.HourlyRate, s.SpaceStatus " +
                        "FROM StudySpace s " +
                        "JOIN HubBranch b ON s.BranchID = b.BranchID " +
                        "WHERE s.BranchID = ? " +
                        "ORDER BY s.SpaceID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, branchID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    StudySpace space = new StudySpace(
                            result.getInt("SpaceID"),
                            result.getString("BranchName"),
                            result.getString("SpaceType"),
                            result.getInt("Capacity"),
                            result.getDouble("HourlyRate"),
                            result.getString("SpaceStatus")
                    );

                    spaces.add(space);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving spaces by branch: "
                    + e.getMessage());
        }

        return spaces;
    }

    public List<Map<String, Object>> getAllStudySpacesForAdmin() {

        List<Map<String, Object>> spaces = new ArrayList<>();

        String sql =
                "SELECT s.SpaceID, s.BranchID, b.BranchName, " +
                        "s.SpaceType, s.Capacity, s.HourlyRate, " +
                        "s.DiscountPercent, s.Amenities, s.SpaceStatus " +
                        "FROM StudySpace s " +
                        "JOIN HubBranch b ON s.BranchID = b.BranchID " +
                        "ORDER BY s.SpaceID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                Map<String, Object> space = new HashMap<>();

                space.put("spaceID", result.getInt("SpaceID"));
                space.put("branchID", result.getInt("BranchID"));
                space.put("branchName", result.getString("BranchName"));
                space.put("spaceType", result.getString("SpaceType"));
                space.put("capacity", result.getInt("Capacity"));
                space.put("hourlyRate", result.getBigDecimal("HourlyRate"));
                space.put("discountPercent", result.getBigDecimal("DiscountPercent"));
                space.put("amenities", result.getString("Amenities"));
                space.put("spaceStatus", result.getString("SpaceStatus"));

                spaces.add(space);
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving admin study spaces: "
                    + e.getMessage());
        }

        return spaces;
    }

    public int addStudySpace(
            int branchID,
            String spaceType,
            int capacity,
            BigDecimal hourlyRate,
            BigDecimal discountPercent,
            String amenities,
            String spaceStatus) {

        String sql = "INSERT INTO StudySpace " +
                "(BranchID, SpaceType, Capacity, HourlyRate, " +
                "DiscountPercent, Amenities, SpaceStatus) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, branchID);
            statement.setString(2, spaceType);
            statement.setInt(3, capacity);
            statement.setBigDecimal(4, hourlyRate);
            statement.setBigDecimal(5, discountPercent);
            statement.setString(6, amenities);
            statement.setString(7, spaceStatus);

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted > 0) {
                try (ResultSet result = statement.getGeneratedKeys()) {
                    if (result.next()) {
                        return result.getInt(1);
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Error adding study space: " + e.getMessage());
        }

        return -1;
    }
}
