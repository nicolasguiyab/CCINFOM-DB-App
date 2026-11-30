package dao;

import database.DatabaseConnection;
import model.Reservation;
import dao.StudySpaceDAO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.sql.Date;
import java.sql.Time;
import java.util.HashMap;
import java.util.Map;

public class ReservationDAO {

    public ArrayList<Reservation> getAllReservations() {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT BookingID, CustomerID, SpaceID, " +
                "BookingDate, StartTime, EndTime, BookingStatus, " +
                "HourlyRateAtBooking, TotalPrice " +
                "FROM Reservation ORDER BY BookingID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                Reservation reservation = new Reservation(
                        result.getInt("BookingID"),
                        result.getInt("CustomerID"),
                        result.getInt("SpaceID"),
                        result.getDate("BookingDate"),
                        result.getTime("StartTime"),
                        result.getTime("EndTime"),
                        result.getString("BookingStatus"),
                        result.getBigDecimal("HourlyRateAtBooking"),
                        result.getBigDecimal("TotalPrice")
                );

                reservations.add(reservation);
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving reservations: "
                    + e.getMessage());
        }

        return reservations;
    }

    public Reservation searchReservationByID(int bookingID) {

        String sql = "SELECT BookingID, CustomerID, SpaceID, " +
                "BookingDate, StartTime, EndTime, BookingStatus, " +
                "HourlyRateAtBooking, TotalPrice " +
                "FROM Reservation WHERE BookingID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new Reservation(
                            result.getInt("BookingID"),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );
                }
            }
        } catch (SQLException e) {
            System.out.println("Error searching for reservation: " + e.getMessage());
        }

        return null;
    }

    public boolean updateReservationStatus(int bookingID, String status) {

        String currentStatus;
        int spaceID;

        try (Connection connection = DatabaseConnection.getConnection()) {

            // Start transaction.
            connection.setAutoCommit(false);

            try {
                // Step 1: Retrieve and lock the reservation.
                String selectSQL = "SELECT BookingStatus, SpaceID " +
                        "FROM Reservation WHERE BookingID = ? FOR UPDATE";

                try (PreparedStatement statement = connection.prepareStatement(selectSQL)) {

                    statement.setInt(1, bookingID);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            System.out.println("Reservation not found.");
                            connection.rollback();
                            return false;
                        }

                        currentStatus = resultSet.getString("BookingStatus");
                        spaceID = resultSet.getInt("SpaceID");
                    }
                }

                // Step 2: Validate the status transition.
                boolean allowed = false;

                switch (currentStatus) {
                    case "Pending":
                        allowed = status.equalsIgnoreCase("Confirmed")
                                || status.equalsIgnoreCase("Cancelled");
                        break;

                    case "Confirmed":
                        allowed = status.equalsIgnoreCase("CheckedIn")
                                || status.equalsIgnoreCase("Cancelled");
                        break;

                    case "CheckedIn":
                        allowed = status.equalsIgnoreCase("Completed");
                        break;

                    case "Completed":
                    case "Cancelled":
                        allowed = false;
                        break;
                }

                if (!allowed) {
                    System.out.println("Invalid reservation status transition.");
                    connection.rollback();
                    return false;
                }

                // Step 3: Check whether the space can be occupied.
                if (status.equalsIgnoreCase("CheckedIn")) {

                    String spaceSQL = "UPDATE StudySpace " +
                            "SET SpaceStatus = 'Occupied' " +
                            "WHERE SpaceID = ? AND SpaceStatus = 'Available'";

                    try (PreparedStatement statement = connection.prepareStatement(spaceSQL)) {

                        statement.setInt(1, spaceID);

                        if (statement.executeUpdate() == 0) {
                            System.out.println("Study space is unavailable.");
                            connection.rollback();
                            return false;
                        }
                    }
                }

                // Step 4: Update reservation status.
                String updateSQL = "UPDATE Reservation " +
                        "SET BookingStatus = ? WHERE BookingID = ?";

                try (PreparedStatement statement = connection.prepareStatement(updateSQL)) {

                    statement.setString(1, status);
                    statement.setInt(2, bookingID);

                    statement.executeUpdate();
                }

                // Step 5: Release the space if the reservation is completed.
                if (status.equalsIgnoreCase("Completed")) {

                    String releaseSQL = "UPDATE StudySpace " +
                            "SET SpaceStatus = 'Available' " +
                            "WHERE SpaceID = ? " +
                            "AND SpaceStatus = 'Occupied' " +
                            "AND NOT EXISTS (" +
                            "SELECT 1 FROM Reservation " +
                            "WHERE SpaceID = ? " +
                            "AND BookingStatus = 'CheckedIn')";

                    try (PreparedStatement statement = connection.prepareStatement(releaseSQL)) {

                        statement.setInt(1, spaceID);
                        statement.setInt(2, spaceID);

                        statement.executeUpdate();
                    }
                }

                // Step 6: Commit all changes.
                connection.commit();

                System.out.println("Reservation status updated successfully.");
                return true;

            } catch (SQLException e) {

                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Error updating reservation status: " + e.getMessage());
        }

        return false;
    }

    public boolean cancelReservation(int bookingID, int customerID) {

        String sql = "UPDATE Reservation " +
                "SET BookingStatus = 'Cancelled' " +
                "WHERE BookingID = ? " +
                "AND CustomerID = ? " +
                "AND LOWER(BookingStatus) IN ('pending', 'confirmed')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingID);
            statement.setInt(2, customerID);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println("Reservation cancelled successfully.");
                return true;
            }

            System.out.println("Reservation cannot be cancelled or does not belong to this customer.");

        } catch (SQLException e) {
            System.out.println("Error cancelling reservation: " + e.getMessage());
        }

        return false;
    }

    private int addReservation(Connection connection,
                               Reservation reservation) throws SQLException {

        String sql = "INSERT INTO Reservation " +
                "(CustomerID, SpaceID, BookingDate, StartTime, EndTime, " +
                "BookingStatus, HourlyRateAtBooking, TotalPrice) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(
                sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, reservation.getCustomerID());
            statement.setInt(2, reservation.getSpaceID());
            statement.setDate(3, reservation.getBookingDate());
            statement.setTime(4, reservation.getStartTime());
            statement.setTime(5, reservation.getEndTime());
            statement.setString(6, reservation.getBookingStatus());
            statement.setBigDecimal(7, reservation.getHourlyRateAtBooking());
            statement.setBigDecimal(8, reservation.getTotalPrice());

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted == 1) {
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getInt(1);
                    }
                }
            }
        }

        return -1;
    }

    public int createReservation(int customerID, int spaceID, Date bookingDate,
                                     Time startTime, Time endTime) {

        // Validate the booking date.
        if (bookingDate.toLocalDate().isBefore(java.time.LocalDate.now())) {
            System.out.println("Booking date cannot be in the past.");
            return -1;
        }

        // Prevent booking a time that has already passed today.
        if (bookingDate.toLocalDate().isEqual(java.time.LocalDate.now())
                && !startTime.toLocalTime().isAfter(java.time.LocalTime.now())) {

            System.out.println("Reservation time has already passed.");
            return -1;
        }

        // Step 1: Validate the reservation time.
        if (endTime.toLocalTime().compareTo(startTime.toLocalTime()) <= 0) {
            System.out.println("End time must be later than start time.");
            return -1;
        }

        // Ensure reservation times follow 30-minute intervals.
        if (startTime.toLocalTime().getMinute() % 30 != 0
                || endTime.toLocalTime().getMinute() % 30 != 0
                || startTime.toLocalTime().getSecond() != 0
                || endTime.toLocalTime().getSecond() != 0) {

            System.out.println("Reservation times must follow 30-minute intervals.");
            return -1;
        }

        // Step 2: Retrieve and validate the customer.
        CustomerDAO customerDAO = new CustomerDAO();

        model.Customer customer =
                customerDAO.searchCustomerByID(customerID);

        if (customer == null) {
            System.out.println("Customer ID does not exist.");
            return -1;
        }

        boolean isStudent =
                "Student".equalsIgnoreCase(customer.getCustomerType());

        // Step 3: Check whether the study space exists.
        StudySpaceDAO studySpaceDAO = new StudySpaceDAO();

        if (!studySpaceDAO.studySpaceExists(spaceID)) {
            System.out.println("Study Space ID does not exist.");
            return -1;
        }

        HubBranchDAO hubBranchDAO = new HubBranchDAO();

        if (!hubBranchDAO.isWithinOperatingHours(spaceID, startTime, endTime)) {
            System.out.println("Reservation time is outside branch operating hours.");
            return -1;
        }

        if (!studySpaceDAO.isSpaceBookable(spaceID)) {
            System.out.println("This study space is currently unavailable.");
            return -1;
        }

        //removed step 4: check availability

        // Step 5: Retrieve the discounted hourly rate.
        BigDecimal hourlyRate =
                studySpaceDAO.getHourlyRate(spaceID, isStudent);

        if (hourlyRate == null) {
            System.out.println("Unable to retrieve the hourly rate.");
            return -1;
        }

        // Step 6: Calculate the reservation duration.
        long minutes = Duration.between(
                startTime.toLocalTime(),
                endTime.toLocalTime()
        ).toMinutes();

        BigDecimal durationHours = BigDecimal.valueOf(minutes)
                .divide(new BigDecimal("60"), 2, RoundingMode.HALF_UP);

        // Step 7: Calculate the total price.
        BigDecimal totalPrice = hourlyRate.multiply(durationHours)
                .setScale(2, RoundingMode.HALF_UP);

        // Step 8: Create the reservation object.
        Reservation reservation = new Reservation(
                0,
                customerID,
                spaceID,
                bookingDate,
                startTime,
                endTime,
                "Pending",
                hourlyRate,
                totalPrice
        );

        int bookingID = addReservationSafely(reservation);

        if (bookingID > 0) {
            System.out.println("Reservation created successfully!");
            System.out.println("Booking ID: " + bookingID);
            System.out.println("Hourly rate after discount: ₱" + hourlyRate);
            System.out.println("Duration: " + durationHours + " hours");
            System.out.println("Total price: ₱" + totalPrice);
        }

        return bookingID;
    }

    private boolean isSpaceAvailable(Connection connection,
                                     int spaceID,
                                     Date bookingDate,
                                     Time startTime,
                                     Time endTime) throws SQLException {

        String sql = "SELECT COUNT(*) FROM Reservation " +
                "WHERE SpaceID = ? " +
                "AND BookingDate = ? " +
                "AND BookingStatus IN ('Pending', 'Confirmed', 'CheckedIn') " +
                "AND StartTime < ? " +
                "AND EndTime > ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);
            statement.setDate(2, bookingDate);
            statement.setTime(3, endTime);
            statement.setTime(4, startTime);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt(1) == 0;
                }
            }
        }

        return false;
    }

    public ArrayList<Reservation> getReservationByCustomer(int customerID) {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT * FROM Reservation " +
                "WHERE CustomerID = ? " +
                "ORDER BY BookingDate DESC, StartTime DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    Reservation reservation = new Reservation(
                            result.getInt("BookingID"),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );

                    reservations.add(reservation);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving customer reservation: " +e.getMessage());
        }

        return reservations;
    }

    public ArrayList<Reservation> getReservationsByStatus(String status) {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT * FROM Reservation " +
                "WHERE BookingStatus = ? " +
                "ORDER BY BookingDate DESC, StartTime DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Reservation reservation = new Reservation(
                            result.getInt(("BookingID")),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );

                    reservations.add(reservation);

                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving reservations by status: " + e.getMessage());
        }

        return reservations;
    }

    public ArrayList<Reservation> getReservationByDate(Date bookingDate) {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT * FROM Reservation " +
                "WHERE BookingDate = ? " +
                "ORDER BY StartTime ASC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, bookingDate);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Reservation reservation = new Reservation(
                            result.getInt("BookingID"),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );

                    reservations.add(reservation);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error in retrieving by date: " + e.getMessage());
        }

        return reservations;
    }

    public ArrayList<Reservation> getReservationBySpace(int spaceID) {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT * FROM Reservation " +
                "WHERE SpaceID = ? " +
                "ORDER BY BookingDate DESC, StartTime DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Reservation reservation = new Reservation(
                            result.getInt("BookingID"),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );

                    reservations.add(reservation);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error in retrieving reservation: " + e.getMessage());
        }

        return reservations;
    }

    public ArrayList<Reservation> getUpcomingReservations(int customerID) {

        ArrayList<Reservation> reservations = new ArrayList<>();

        String sql = "SELECT * FROM Reservation " +
                "WHERE CustomerID = ? " +
                "AND (BookingDate > CURRENT_DATE " +
                "OR (BookingDate = CURRENT_DATE AND StartTime > CURRENT_TIME)) " +
                "AND BookingStatus IN ('Pending', 'Confirmed') " +
                "ORDER BY BookingDate ASC, StartTime ASC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Reservation reservation = new Reservation(
                            result.getInt("BookingID"),
                            result.getInt("CustomerID"),
                            result.getInt("SpaceID"),
                            result.getDate("BookingDate"),
                            result.getTime("StartTime"),
                            result.getTime("EndTime"),
                            result.getString("BookingStatus"),
                            result.getBigDecimal("HourlyRateAtBooking"),
                            result.getBigDecimal("TotalPrice")
                    );

                    reservations.add(reservation);
                }
            }

        } catch (SQLException e) {
            System.out.println("Errror retrieving upcoming reservations: " + e.getMessage());
        }

        return reservations;
    }

    public BigDecimal getTotalRevenueBySpace(int spaceID) {

        String sql = "SELECT COALESCE(SUM(TotalPrice), 0) " +
                "FROM Reservation " +
                "WHERE SpaceID = ? " +
                "AND BookingStatus = 'Completed'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getBigDecimal(1);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error calculating space revenue: " + e.getMessage());
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal getTotalRevenue() {

        String sql = "SELECT COALESCE(SUM(TotalPrice), 0) " +
                "FROM Reservation " +
                "WHERE BookingStatus = 'Completed'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            ResultSet result = statement.executeQuery();

            if (result.next()) {
                return result.getBigDecimal(1);
            }

        } catch (SQLException e) {
            System.out.println("Error in calculating revenue: " + e.getMessage());
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal getTotalRevenueByBranch(int branchID) {

        String sql = "SELECT COALESCE(SUM(r.TotalPrice), 0) " +
                "FROM Reservation r " +
                "JOIN StudySpace s ON r.SpaceID = s.SpaceID " +
                "WHERE s.BranchID = ? " +
                "AND r.BookingStatus = 'Completed'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, branchID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getBigDecimal(1);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error calculating branch expence: " + e.getMessage());
        }

        return BigDecimal.ZERO;
    }

    public BigDecimal getMonthlyRevenue(int month, int year) {

        String sql = "SELECT COALESCE(SUM(TotalPrice), 0) " +
                "FROM Reservation " +
                "WHERE MONTH(BookingDate) = ? " +
                "AND YEAR(BookingDate) = ? " +
                "AND BookingStatus = 'Completed'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, month);
            statement.setInt(2, year);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getBigDecimal(1);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error calculating monthly revenue: " + e.getMessage());
        }

        return BigDecimal.ZERO;
    }



    public ArrayList<Map<String, String>> getReservationSlots(
            int spaceID, Date bookingDate) {

        ArrayList<Map<String, String>> slots = new ArrayList<>();

        String sql =
                "SELECT StartTime, EndTime, BookingStatus, PaymentStatus " +
                        "FROM Reservation " +
                        "WHERE SpaceID = ? " +
                        "AND BookingDate = ? " +
                        "AND BookingStatus IN ('Pending', 'Confirmed', 'CheckedIn') " +
                        "ORDER BY StartTime ASC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);
            statement.setDate(2, bookingDate);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Map<String, String> slot = new HashMap<>();

                    slot.put("startTime",
                            result.getTime("StartTime").toString());

                    slot.put("endTime",
                            result.getTime("EndTime").toString());

                    slot.put("bookingStatus",
                            result.getString("BookingStatus"));

                    slot.put("paymentStatus",
                            result.getString("PaymentStatus"));

                    slots.add(slot);
                }
            }

        } catch (SQLException e) {
            System.out.println(
                    "Error retrieving reservation slots: " + e.getMessage()
            );
        }

        return slots;
    }


    public ArrayList<Map<String, String>> getReservationsByMonth(
            int spaceID, int month, int year) {

        ArrayList<Map<String, String>> reservations = new ArrayList<>();

        String sql =
                "SELECT BookingDate, StartTime, EndTime, " +
                        "BookingStatus, PaymentStatus " +
                        "FROM Reservation " +
                        "WHERE SpaceID = ? " +
                        "AND MONTH(BookingDate) = ? " +
                        "AND YEAR(BookingDate) = ? " +
                        "AND BookingStatus IN ('Pending', 'Confirmed', 'CheckedIn') " +
                        "ORDER BY BookingDate, StartTime";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, spaceID);
            statement.setInt(2, month);
            statement.setInt(3, year);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Map<String, String> reservation = new HashMap<>();

                    reservation.put("bookingDate",
                            result.getDate("BookingDate").toString());

                    reservation.put("startTime",
                            result.getTime("StartTime").toString());

                    reservation.put("endTime",
                            result.getTime("EndTime").toString());

                    reservation.put("bookingStatus",
                            result.getString("BookingStatus"));

                    reservation.put("paymentStatus",
                            result.getString("PaymentStatus"));

                    reservations.add(reservation);
                }
            }

        } catch (SQLException e) {
            System.out.println(
                    "Error retrieving monthly reservations: " + e.getMessage()
            );
        }

        return reservations;
    }

    //retrieves reservations only to that specific customer
    public ArrayList<Map<String, String>> getCustomerReservationDetails(int customerID) {

        ArrayList<Map<String, String>> reservations = new ArrayList<>();

        String sql =
                "SELECT r.BookingID, r.BookingDate, r.StartTime, r.EndTime, " +
                        "r.BookingStatus, r.PaymentStatus, r.TotalPrice, " +
                        "s.SpaceType, b.BranchName " +
                        "FROM Reservation r " +
                        "JOIN StudySpace s ON r.SpaceID = s.SpaceID " +
                        "JOIN HubBranch b ON s.BranchID = b.BranchID " +
                        "WHERE r.CustomerID = ? " +
                        "ORDER BY r.BookingDate DESC, r.StartTime DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    Map<String, String> reservation = new HashMap<>();

                    reservation.put("bookingID",
                            String.valueOf(result.getInt("BookingID")));

                    reservation.put("bookingDate",
                            result.getDate("BookingDate").toString());

                    reservation.put("startTime",
                            result.getTime("StartTime").toString());

                    reservation.put("endTime",
                            result.getTime("EndTime").toString());

                    reservation.put("bookingStatus",
                            result.getString("BookingStatus"));

                    reservation.put("paymentStatus",
                            result.getString("PaymentStatus"));

                    reservation.put("totalPrice",
                            result.getBigDecimal("TotalPrice").toPlainString());

                    reservation.put("spaceType",
                            result.getString("SpaceType"));

                    reservation.put("branchName",
                            result.getString("BranchName"));

                    reservations.add(reservation);
                }

            }

        } catch (SQLException e) {
            System.out.println(
                    "Error retrieving customer reservation details: "
                            + e.getMessage()
            );
        }

        return reservations;
    }


    //checks if the reservation is expired
    public int expirePastReservations() {

        String sql =
                "UPDATE Reservation " +
                        "SET BookingStatus = 'Expired' " +
                        "WHERE (BookingDate < CURRENT_DATE " +
                        "OR (BookingDate = CURRENT_DATE AND EndTime <= CURRENT_TIME)) " +
                        "AND BookingStatus IN ('Pending', 'Confirmed')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            return statement.executeUpdate();

        } catch (SQLException e) {

            System.out.println(
                    "Error expiring past reservations: " + e.getMessage()
            );

            return -1;
        }
    }

    private int addReservationSafely(Reservation reservation) {

        String lockSQL = "SELECT SpaceID FROM StudySpace " +
                "WHERE SpaceID = ? FOR UPDATE";

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Step 1: Lock the study space.
                try (PreparedStatement statement =
                             connection.prepareStatement(lockSQL)) {

                    statement.setInt(1, reservation.getSpaceID());

                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            connection.rollback();
                            return -1;
                        }
                    }
                }

                // Step 2: Check availability.
                if (!isSpaceAvailable(
                        connection,
                        reservation.getSpaceID(),
                        reservation.getBookingDate(),
                        reservation.getStartTime(),
                        reservation.getEndTime())) {

                    connection.rollback();
                    return -1;
                }

                // Step 3: Insert and retrieve BookingID.
                int bookingID = addReservation(connection, reservation);

                if (bookingID <= 0) {
                    connection.rollback();
                    return -1;
                }

                // Step 4: Commit transaction.
                connection.commit();

                return bookingID;

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Error creating reservation: " + e.getMessage());
            return -1;
        }
    }

    public Map<String, String> getReservationPaymentDetails(
            int bookingID, int customerID) {

        String sql =
                "SELECT r.BookingID, r.BookingDate, r.StartTime, r.EndTime, " +
                        "r.BookingStatus, r.PaymentStatus, r.HourlyRateAtBooking, " +
                        "r.TotalPrice, s.SpaceType, b.BranchName " +
                        "FROM Reservation r " +
                        "JOIN StudySpace s ON r.SpaceID = s.SpaceID " +
                        "JOIN HubBranch b ON s.BranchID = b.BranchID " +
                        "WHERE r.BookingID = ? AND r.CustomerID = ?";

        Map<String, String> details = new HashMap<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingID);
            statement.setInt(2, customerID);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    details.put("bookingID", result.getString("BookingID"));
                    details.put("bookingDate", result.getString("BookingDate"));
                    details.put("startTime", result.getString("StartTime"));
                    details.put("endTime", result.getString("EndTime"));
                    details.put("bookingStatus", result.getString("BookingStatus"));
                    details.put("paymentStatus", result.getString("PaymentStatus"));
                    details.put("hourlyRate", result.getString("HourlyRateAtBooking"));
                    details.put("totalPrice", result.getString("TotalPrice"));
                    details.put("spaceType", result.getString("SpaceType"));
                    details.put("branchName", result.getString("BranchName"));

                    return details;
                }
            }

        } catch (SQLException e) {
            System.out.println(
                    "Error retrieving reservation payment details: "
                            + e.getMessage()
            );
        }

        return null;
    }

}
