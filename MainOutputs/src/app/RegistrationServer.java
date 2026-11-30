package app;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import dao.CustomerDAO;
import dao.StudySpaceDAO;
import dao.HubBranchDAO;
import dao.ReservationDAO;
import dao.AdminDAO;
import dao.ReportDAO;
import model.Customer;
import model.HubBranch;
import model.StudySpace;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class RegistrationServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress(PORT), 0
        );

        server.createContext("/api/register",
                RegistrationServer::handleRegistration);

        server.createContext("/api/login", RegistrationServer::handleLogin);

        server.createContext("/api/customer",
                RegistrationServer::handleGetCustomer);

        server.createContext("/api/branches",
                RegistrationServer::handleGetBranches);

        server.createContext("/api/study-spaces",
                RegistrationServer::handleGetStudySpaces);

        server.createContext("/api/reservations",
                RegistrationServer::handleCreateReservation);

        server.createContext("/api/operating-hours",
                RegistrationServer::handleGetOperatingHours);

        server.createContext("/api/reservation-slots",
                RegistrationServer::handleGetReservationSlots);

        server.createContext("/api/monthly-reservations",
                RegistrationServer::handleGetMonthlyReservations);

        server.createContext("/api/customer-reservations",
                RegistrationServer::handleGetCustomerReservations);

        server.createContext("/api/reservation-details",
                RegistrationServer::handleReservationDetails);

        server.createContext("/api/admin-login",
                RegistrationServer::handleAdminLogin);

        server.createContext("/api/admin-dashboard",
                RegistrationServer::handleAdminDashboard);

        server.createContext("/api/admin-reports",
                RegistrationServer::handleAdminReports);

        server.createContext("/api/admin-study-spaces",
                RegistrationServer::handleAdminStudySpaces);

        server.createContext("/api/admin-add-study-space",
                RegistrationServer::handleAddStudySpace);

        server.createContext("/api/cancel-reservation",
                RegistrationServer::handleCancelReservation);

        server.createContext("/", RegistrationServer::handleStaticFiles);

        runReservationExpirationCheck();

        server.start();

        System.out.println("Study Hub server started!");
        System.out.println("Registration API: http://localhost:" + PORT
                + "/api/register");
    }

    private static void handleRegistration(HttpExchange exchange)
            throws IOException {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods", "POST, OPTIONS");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers", "Content-Type");


        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> data = parseFormData(requestBody);

            String customerType = data.get("customerType");

            if (customerType == null ||
                    (!customerType.equals("Student")
                            && !customerType.equals("Regular"))) {

                sendResponse(exchange, 400,
                        "Invalid customer type.");
                return;
            }

            Customer customer = new Customer(
                    0,
                    data.get("studentID"),
                    data.get("govID"),
                    data.get("idType"),
                    data.get("firstName"),
                    data.get("lastName"),
                    data.get("email"),
                    data.get("mobileNumber"),
                    data.get("university"),
                    data.get("streetAddress"),
                    data.get("city"),
                    customerType
            );

            CustomerDAO customerDAO = new CustomerDAO();

            int customerID = customerDAO.registerCustomer(
                    customer,
                    data.get("password")
            );

            if (customerID > 0) {
                sendResponse(exchange, 200,
                        "Registration successful! Your Customer ID is: "
                                + customerID);
            } else {
                sendResponse(exchange, 400,
                        "Registration failed. Please check your information.");
            }

        } catch (Exception e) {

            e.printStackTrace();

            sendResponse(exchange, 500,
                    "An error occurred during registration.");
        }
    }

    private static void handleLogin(HttpExchange exchange) throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> data = parseFormData(requestBody);

            int customerID = Integer.parseInt(data.get("customerID"));
            String password = data.get("password");

            CustomerDAO customerDAO = new CustomerDAO();

            boolean authenticated =
                    customerDAO.authenticateUser(customerID, password);

            if (authenticated) {
                sendResponse(exchange, 200, "Login successful!");
            } else {
                sendResponse(exchange, 401, "Invalid Customer ID or password.");
            }

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid Customer ID.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "An error occurred during login.");
        }
    }

    private static Map<String, String> parseFormData(String body) {

        Map<String, String> data = new HashMap<>();

        for (String pair : body.split("&")) {

            String[] parts = pair.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0], StandardCharsets.UTF_8);

            String value = parts.length > 1
                    ? URLDecoder.decode(parts[1],
                    StandardCharsets.UTF_8)
                    : "";

            data.put(key, value);
        }

        return data;
    }

    private static void sendResponse(
            HttpExchange exchange, int status, String message)
            throws IOException {

        byte[] response = message.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "text/plain; charset=UTF-8");

        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers", "Content-Type"
        );
    }


    private static void handleGetCustomer(HttpExchange exchange) throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int customerID = Integer.parseInt(data.get("customerID"));

            CustomerDAO customerDAO = new CustomerDAO();
            Customer customer = customerDAO.searchCustomerByID(customerID);

            if (customer == null) {
                sendResponse(exchange, 404, "Customer not found.");
                return;
            }

            String fullName = customer.getFirstName() + " "
                    + customer.getLastName();

            String json = "{\"customerID\":" + customer.getCustomerID()
                    + ",\"customerName\":\""
                    + fullName.replace("\\", "\\\\").replace("\"", "\\\"")
                    + "\"}";

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json);

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid Customer ID.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to retrieve customer.");
        }
    }


    private static void handleGetBranches(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            HubBranchDAO dao = new HubBranchDAO();
            ArrayList<HubBranch> branches = dao.getAllBranches();

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < branches.size(); i++) {

                HubBranch branch = branches.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"branchID\":").append(branch.getBranchID()).append(",")
                        .append("\"branchName\":\"").append(jsonEscape(branch.getBranchName())).append("\",")
                        .append("\"city\":\"").append(jsonEscape(branch.getCity())).append("\"")
                        .append("}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to retrieve branches.");
        }
    }


    private static void handleGetStudySpaces(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int branchID = Integer.parseInt(data.get("branchID"));

            StudySpaceDAO dao = new StudySpaceDAO();

            ArrayList<StudySpace> spaces =
                    dao.getStudySpacesByBranch(branchID);

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < spaces.size(); i++) {

                StudySpace space = spaces.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"spaceID\":").append(space.getSpaceID()).append(",")
                        .append("\"spaceType\":\"").append(jsonEscape(space.getSpaceType())).append("\",")
                        .append("\"capacity\":").append(space.getCapacity()).append(",")
                        .append("\"hourlyRate\":").append(space.getHourlyRate()).append(",")
                        .append("\"spaceStatus\":\"").append(jsonEscape(space.getSpaceStatus())).append("\"")
                        .append("}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid branch ID.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to retrieve study spaces.");
        }
    }


    private static String jsonEscape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static void handleCreateReservation(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            runReservationExpirationCheck();

            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> data = parseFormData(requestBody);

            int customerID = Integer.parseInt(data.get("customerID"));
            int spaceID = Integer.parseInt(data.get("spaceID"));

            java.sql.Date bookingDate =
                    java.sql.Date.valueOf(data.get("reservationDate"));

            java.sql.Time startTime =
                    java.sql.Time.valueOf(data.get("startTime") + ":00");

            java.sql.Time endTime =
                    java.sql.Time.valueOf(data.get("endTime") + ":00");

            ReservationDAO reservationDAO = new ReservationDAO();

            int bookingID = reservationDAO.createReservation(
                    customerID,
                    spaceID,
                    bookingDate,
                    startTime,
                    endTime
            );

            if (bookingID > 0) {
                String json = "{\"success\":true,\"bookingID\":" + bookingID +
                        ",\"message\":\"Reservation created successfully!\"}";

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json; charset=UTF-8"
                );

                sendResponse(exchange, 200, json);

            } else {
                sendResponse(
                        exchange,
                        400,
                        "Reservation failed. The selected space may be unavailable, " +
                                "the time may be invalid, or the branch may be closed."
                );
            }

        } catch (IllegalArgumentException e) {
            sendResponse(exchange, 400, "Invalid reservation information.");
        } catch (Exception e) {
            e.printStackTrace();

            sendResponse(
                    exchange,
                    500,
                    "An error occurred while creating your reservation."
            );
        }
    }


    private static void handleGetOperatingHours(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int branchID = Integer.parseInt(data.get("branchID"));

            HubBranchDAO dao = new HubBranchDAO();

            String[] hours = dao.getOperatingHours(branchID);

            if (hours == null) {
                sendResponse(exchange, 404,
                        "Operating hours not found.");
                return;
            }

            String json = "{"
                    + "\"openingTime\":\"" + jsonEscape(hours[0]) + "\","
                    + "\"closingTime\":\"" + jsonEscape(hours[1]) + "\""
                    + "}";

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json);

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid branch ID.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500,
                    "Unable to retrieve operating hours.");
        }
    }


    private static void handleGetReservationSlots(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int spaceID = Integer.parseInt(data.get("spaceID"));

            java.sql.Date bookingDate =
                    java.sql.Date.valueOf(data.get("bookingDate"));

            runReservationExpirationCheck();
            ReservationDAO dao = new ReservationDAO();

            ArrayList<Map<String, String>> slots =
                    dao.getReservationSlots(spaceID, bookingDate);

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < slots.size(); i++) {

                Map<String, String> slot = slots.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"startTime\":\"")
                        .append(jsonEscape(slot.get("startTime")))
                        .append("\",")

                        .append("\"endTime\":\"")
                        .append(jsonEscape(slot.get("endTime")))
                        .append("\",")

                        .append("\"bookingStatus\":\"")
                        .append(jsonEscape(slot.get("bookingStatus")))
                        .append("\",")

                        .append("\"paymentStatus\":\"")
                        .append(jsonEscape(slot.get("paymentStatus")))
                        .append("\"")

                        .append("}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (IllegalArgumentException e) {
            sendResponse(exchange, 400, "Invalid reservation information.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500,
                    "Unable to retrieve reservation slots.");
        }
    }


    private static void handleGetMonthlyReservations(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int spaceID = Integer.parseInt(data.get("spaceID"));
            int month = Integer.parseInt(data.get("month"));
            int year = Integer.parseInt(data.get("year"));

            if (month < 1 || month > 12 || year < 1) {
                sendResponse(exchange, 400, "Invalid month or year.");
                return;
            }

            runReservationExpirationCheck();
            ReservationDAO dao = new ReservationDAO();

            ArrayList<Map<String, String>> reservations =
                    dao.getReservationsByMonth(spaceID, month, year);

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < reservations.size(); i++) {

                Map<String, String> reservation = reservations.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"bookingDate\":\"")
                        .append(jsonEscape(reservation.get("bookingDate")))
                        .append("\",")

                        .append("\"startTime\":\"")
                        .append(jsonEscape(reservation.get("startTime")))
                        .append("\",")

                        .append("\"endTime\":\"")
                        .append(jsonEscape(reservation.get("endTime")))
                        .append("\",")

                        .append("\"bookingStatus\":\"")
                        .append(jsonEscape(reservation.get("bookingStatus")))
                        .append("\",")

                        .append("\"paymentStatus\":\"")
                        .append(jsonEscape(reservation.get("paymentStatus")))
                        .append("\"")

                        .append("}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid reservation parameters.");

        } catch (Exception e) {
            e.printStackTrace();

            sendResponse(
                    exchange,
                    500,
                    "Unable to retrieve monthly reservations."
            );
        }
    }


    private static void handleGetCustomerReservations(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();
            Map<String, String> data = parseFormData(query);

            int customerID = Integer.parseInt(data.get("customerID"));

            if (customerID <= 0) {
                sendResponse(exchange, 400, "Invalid Customer ID.");
                return;
            }

            runReservationExpirationCheck();

            ReservationDAO dao = new ReservationDAO();

            ArrayList<Map<String, String>> reservations =
                    dao.getCustomerReservationDetails(customerID);

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < reservations.size(); i++) {

                Map<String, String> reservation = reservations.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"bookingID\":\"")
                        .append(jsonEscape(reservation.get("bookingID")))
                        .append("\",")

                        .append("\"bookingDate\":\"")
                        .append(jsonEscape(reservation.get("bookingDate")))
                        .append("\",")

                        .append("\"startTime\":\"")
                        .append(jsonEscape(reservation.get("startTime")))
                        .append("\",")

                        .append("\"endTime\":\"")
                        .append(jsonEscape(reservation.get("endTime")))
                        .append("\",")

                        .append("\"bookingStatus\":\"")
                        .append(jsonEscape(reservation.get("bookingStatus")))
                        .append("\",")

                        .append("\"paymentStatus\":\"")
                        .append(jsonEscape(reservation.get("paymentStatus")))
                        .append("\",")

                        .append("\"totalPrice\":\"")
                        .append(jsonEscape(reservation.get("totalPrice")))
                        .append("\",")

                        .append("\"spaceType\":\"")
                        .append(jsonEscape(reservation.get("spaceType")))
                        .append("\",")

                        .append("\"branchName\":\"")
                        .append(jsonEscape(reservation.get("branchName")))
                        .append("\"")

                        .append("}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid Customer ID.");

        } catch (Exception e) {
            e.printStackTrace();

            sendResponse(exchange, 500,
                    "Unable to retrieve customer reservations.");
        }
    }


    private static void runReservationExpirationCheck() {

        ReservationDAO reservationDAO = new ReservationDAO();

        int expiredCount = reservationDAO.expirePastReservations();

        if (expiredCount > 0) {
            System.out.println(
                    expiredCount + " past reservation(s) marked as Expired."
            );
        }
    }

    private static void handleReservationDetails(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();

            if (query == null) {
                sendResponse(exchange, 400, "Missing parameters.");
                return;
            }

            Map<String, String> params = parseFormData(query);

            int bookingID = Integer.parseInt(params.get("bookingID"));
            int customerID = Integer.parseInt(params.get("customerID"));

            ReservationDAO reservationDAO = new ReservationDAO();

            Map<String, String> details =
                    reservationDAO.getReservationPaymentDetails(
                            bookingID, customerID
                    );

            if (details == null) {
                sendResponse(exchange, 404, "Reservation not found.");
                return;
            }

            StringBuilder json = new StringBuilder("{");

            int count = 0;

            for (Map.Entry<String, String> entry : details.entrySet()) {

                if (count > 0) {
                    json.append(",");
                }

                json.append("\"")
                        .append(jsonEscape(entry.getKey()))
                        .append("\":\"")
                        .append(jsonEscape(entry.getValue()))
                        .append("\"");

                count++;
            }

            json.append("}");

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid reservation or customer ID.");

        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to retrieve reservation details.");
        }
    }


    private static void handleAdminLogin(HttpExchange exchange)
            throws IOException {

        // Allow requests from the IntelliJ preview server
        addCorsHeaders(exchange);

        // Handle browser preflight requests
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> formData = parseFormData(requestBody);

            String username = formData.get("username");
            String password = formData.get("password");

            if (username == null || password == null
                    || username.isBlank() || password.isBlank()) {

                exchange.getResponseHeaders().set(
                        "Content-Type", "application/json; charset=UTF-8"
                );

                sendResponse(exchange, 400,
                        "{\"success\":false,\"message\":\"Missing username or password\"}");
                return;
            }

            AdminDAO adminDAO = new AdminDAO();

            boolean authenticated =
                    adminDAO.authenticateAdmin(username, password);

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            if (authenticated) {
                sendResponse(exchange, 200,
                        "{\"success\":true,\"message\":\"Login successful\"}");
            } else {
                sendResponse(exchange, 401,
                        "{\"success\":false,\"message\":\"Invalid username or password\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 500,
                    "{\"success\":false,\"message\":\"Server error during admin login\"}");
        }
    }



    private static void handleAdminDashboard(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            sendResponse(exchange, 405, "Method not allowed");
            return;
        }

        AdminDAO adminDAO = new AdminDAO();

        Map<String, Object> summary = adminDAO.getDashboardSummary();

        List<Map<String, Object>> reservations =
                adminDAO.getRecentReservations();

        StringBuilder json = new StringBuilder();

        json.append("{");

        json.append("\"totalReservations\":")
                .append(summary.getOrDefault("totalReservations", 0));

        json.append(",\"totalCustomers\":")
                .append(summary.getOrDefault("totalCustomers", 0));

        json.append(",\"availableSpaces\":")
                .append(summary.getOrDefault("availableSpaces", 0));

        json.append(",\"totalRevenue\":")
                .append(summary.getOrDefault("totalRevenue", 0));

        json.append(",\"recentReservations\":[");

        for (int i = 0; i < reservations.size(); i++) {

            Map<String, Object> reservation = reservations.get(i);

            if (i > 0) {
                json.append(",");
            }

            json.append("{")
                    .append("\"bookingID\":")
                    .append(reservation.get("bookingID"))
                    .append(",\"customerID\":")
                    .append(reservation.get("customerID"))
                    .append(",\"bookingDate\":\"")
                    .append(jsonEscape(String.valueOf(
                            reservation.get("bookingDate")
                    )))
                    .append("\",\"status\":\"")
                    .append(jsonEscape(String.valueOf(
                            reservation.get("status")
                    )))
                    .append("\"}");
        }

        json.append("]}");

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8"
        );

        sendResponse(exchange, 200, json.toString());
    }


    private static void handleStaticFiles(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")
                && !exchange.getRequestMethod().equalsIgnoreCase("HEAD")) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        // Frontend files are located in MainOutputs/src/app
        Path webRoot = Paths.get("MainOutputs", "src", "app")
                .toAbsolutePath().normalize();

        String requestedPath = exchange.getRequestURI().getPath();

        if (requestedPath.equals("/")) {
            requestedPath = "/login.html";
        }

        Path filePath = webRoot.resolve(
                requestedPath.substring(1)
        ).normalize();

        // Prevent access to files outside the frontend directory.
        if (!filePath.startsWith(webRoot)) {
            sendResponse(exchange, 403, "Access denied.");
            return;
        }

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            sendResponse(exchange, 404, "File not found.");
            return;
        }

        String fileName = filePath.getFileName().toString();

        String contentType = "application/octet-stream";

        if (fileName.endsWith(".html")) {
            contentType = "text/html; charset=UTF-8";
        } else if (fileName.endsWith(".css")) {
            contentType = "text/css; charset=UTF-8";
        } else if (fileName.endsWith(".js")) {
            contentType = "application/javascript; charset=UTF-8";
        } else if (fileName.endsWith(".png")) {
            contentType = "image/png";
        } else if (fileName.endsWith(".jpg")
                || fileName.endsWith(".jpeg")) {
            contentType = "image/jpeg";
        }

        byte[] fileContent = Files.readAllBytes(filePath);

        exchange.getResponseHeaders().set(
                "Content-Type", contentType
        );

        if (exchange.getRequestMethod().equalsIgnoreCase("HEAD")) {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }

        exchange.sendResponseHeaders(200, fileContent.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(fileContent);
        }
    }



    private static void handleAdminReports(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String query = exchange.getRequestURI().getRawQuery();

            if (query == null) {
                sendResponse(exchange, 400, "Missing report parameters.");
                return;
            }

            Map<String, String> params = parseFormData(query);


            String start = params.get("startDate");
            String end = params.get("endDate");
            String reportType = params.get("reportType");

            if (reportType == null || reportType.isBlank()) {
                sendResponse(exchange, 400, "Missing report type.");
                return;
            }

            java.sql.Date startDate = null;
            java.sql.Date endDate = null;

            // Study Space Report does not require dates
            if (!"space".equalsIgnoreCase(reportType)) {

                if (start == null || end == null ||
                        start.isBlank() || end.isBlank()) {
                    sendResponse(exchange, 400,
                            "Missing start or end date.");
                    return;
                }

                startDate = java.sql.Date.valueOf(start);
                endDate = java.sql.Date.valueOf(end);

                if (endDate.before(startDate)) {
                    sendResponse(exchange, 400,
                            "End date cannot be earlier than start date.");
                    return;
                }
            }


            ReportDAO reportDAO = new ReportDAO();
            StringBuilder json = new StringBuilder("{");

            // RESERVATION REPORT
            if ("reservation".equalsIgnoreCase(reportType)) {

                Map<String, Object> report =
                        reportDAO.getReservationReport(startDate, endDate);

                json.append("\"reportType\":\"reservation\",")
                        .append("\"totalRecords\":")
                        .append(report.getOrDefault("totalRecords", 0))
                        .append(",\"completed\":")
                        .append(report.getOrDefault("completed", 0))
                        .append(",\"pending\":")
                        .append(report.getOrDefault("pending", 0))
                        .append(",\"totalAmount\":")
                        .append(report.getOrDefault("totalAmount", 0))
                        .append(",\"reservations\":[");

                List<Map<String, Object>> reservations =
                        (List<Map<String, Object>>) report.get("reservations");

                if (reservations != null) {
                    for (int i = 0; i < reservations.size(); i++) {

                        Map<String, Object> reservation = reservations.get(i);

                        if (i > 0) {
                            json.append(",");
                        }

                        json.append("{")
                                .append("\"bookingID\":")
                                .append(reservation.get("bookingID"))
                                .append(",\"customerID\":")
                                .append(reservation.get("customerID"))
                                .append(",\"bookingDate\":\"")
                                .append(jsonEscape(String.valueOf(
                                        reservation.get("bookingDate"))))
                                .append("\",\"status\":\"")
                                .append(jsonEscape(String.valueOf(
                                        reservation.get("status"))))
                                .append("\",\"paymentStatus\":\"")
                                .append(jsonEscape(String.valueOf(
                                        reservation.get("paymentStatus"))))
                                .append("\",\"totalPrice\":")
                                .append(reservation.get("totalPrice") == null
                                        ? "0" : reservation.get("totalPrice"))
                                .append("}");
                    }
                }

                json.append("]}");

                // REVENUE REPORT
            } else if ("revenue".equalsIgnoreCase(reportType)) {

                Map<String, Object> report =
                        reportDAO.getRevenueReport(startDate, endDate);

                json.append("\"reportType\":\"revenue\",")
                        .append("\"totalRecords\":")
                        .append(report.getOrDefault("totalRecords", 0))
                        .append(",\"totalIncome\":")
                        .append(report.getOrDefault("totalIncome", 0))
                        .append(",\"totalExpenses\":")
                        .append(report.getOrDefault("totalExpenses", 0))
                        .append(",\"netIncome\":")
                        .append(report.getOrDefault("netIncome", 0))
                        .append(",\"transactions\":[");

                List<Map<String, Object>> transactions =
                        (List<Map<String, Object>>) report.get("transactions");

                if (transactions != null) {
                    for (int i = 0; i < transactions.size(); i++) {

                        Map<String, Object> transaction = transactions.get(i);

                        if (i > 0) {
                            json.append(",");
                        }

                        json.append("{")
                                .append("\"expenseID\":")
                                .append(transaction.get("expenseID"))
                                .append(",\"customerID\":")
                                .append(transaction.get("customerID") == null
                                        ? "null" : transaction.get("customerID"))
                                .append(",\"branchID\":")
                                .append(transaction.get("branchID"))
                                .append(",\"bookingID\":")
                                .append(transaction.get("bookingID") == null
                                        ? "null" : transaction.get("bookingID"))
                                .append(",\"transactionType\":\"")
                                .append(jsonEscape(String.valueOf(
                                        transaction.get("transactionType"))))
                                .append("\",\"expenseType\":\"")
                                .append(jsonEscape(String.valueOf(
                                        transaction.get("expenseType"))))
                                .append("\",\"expenseDate\":\"")
                                .append(jsonEscape(String.valueOf(
                                        transaction.get("expenseDate"))))
                                .append("\",\"amount\":")
                                .append(transaction.get("amount") == null
                                        ? "0" : transaction.get("amount"))
                                .append(",\"description\":\"")
                                .append(jsonEscape(String.valueOf(
                                        transaction.get("description"))))
                                .append("\"}");
                    }
                }

                json.append("]}");

            } else if ("customer".equalsIgnoreCase(reportType)) {

                Map<String, Object> report =
                        reportDAO.getCustomerActivityReport(startDate, endDate);

                json.append("\"reportType\":\"customer\",")
                        .append("\"totalCustomers\":")
                        .append(report.getOrDefault("totalCustomers", 0))
                        .append(",\"studentCustomers\":")
                        .append(report.getOrDefault("studentCustomers", 0))
                        .append(",\"regularCustomers\":")
                        .append(report.getOrDefault("regularCustomers", 0))
                        .append(",\"totalReservations\":")
                        .append(report.getOrDefault("totalReservations", 0))
                        .append(",\"customers\":[");

                List<Map<String, Object>> customers =
                        (List<Map<String, Object>>) report.get("customers");

                if (customers != null) {
                    for (int i = 0; i < customers.size(); i++) {

                        Map<String, Object> customer = customers.get(i);

                        if (i > 0) {
                            json.append(",");
                        }

                        json.append("{")
                                .append("\"customerID\":")
                                .append(customer.get("customerID"))
                                .append(",\"studentID\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("studentID"))))
                                .append("\",\"firstName\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("firstName"))))
                                .append("\",\"lastName\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("lastName"))))
                                .append("\",\"email\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("email"))))
                                .append("\",\"mobileNumber\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("mobileNumber"))))
                                .append("\",\"university\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("university"))))
                                .append("\",\"customerType\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("customerType"))))
                                .append("\",\"reservationCount\":")
                                .append(customer.get("reservationCount"))
                                .append(",\"lastBookingDate\":\"")
                                .append(jsonEscape(String.valueOf(
                                        customer.get("lastBookingDate"))))
                                .append("\"}");
                    }
                }

                json.append("]}");

            } else if ("space".equalsIgnoreCase(reportType)) {

                Map<String, Object> report =
                        reportDAO.getStudySpaceReport();

                json.append("\"reportType\":\"space\",")
                        .append("\"totalSpaces\":")
                        .append(report.getOrDefault("totalSpaces", 0))
                        .append(",\"availableSpaces\":")
                        .append(report.getOrDefault("availableSpaces", 0))
                        .append(",\"occupiedSpaces\":")
                        .append(report.getOrDefault("occupiedSpaces", 0))
                        .append(",\"maintenanceSpaces\":")
                        .append(report.getOrDefault("maintenanceSpaces", 0))
                        .append(",\"spaces\":[");

                List<Map<String, Object>> spaces =
                        (List<Map<String, Object>>) report.get("spaces");

                if (spaces != null) {
                    for (int i = 0; i < spaces.size(); i++) {

                        Map<String, Object> space = spaces.get(i);

                        if (i > 0) {
                            json.append(",");
                        }

                        json.append("{")
                                .append("\"spaceID\":")
                                .append(space.get("spaceID"))
                                .append(",\"branchID\":")
                                .append(space.get("branchID"))
                                .append(",\"spaceType\":\"")
                                .append(jsonEscape(String.valueOf(
                                        space.get("spaceType"))))
                                .append("\",\"capacity\":")
                                .append(space.get("capacity"))
                                .append(",\"hourlyRate\":")
                                .append(space.get("hourlyRate") == null
                                        ? "0" : space.get("hourlyRate"))
                                .append(",\"discountPercent\":")
                                .append(space.get("discountPercent") == null
                                        ? "0" : space.get("discountPercent"))
                                .append(",\"amenities\":\"")
                                .append(jsonEscape(String.valueOf(
                                        space.get("amenities"))))
                                .append("\",\"spaceStatus\":\"")
                                .append(jsonEscape(String.valueOf(
                                        space.get("spaceStatus"))))
                                .append("\"}");
                    }
                }

                json.append("]}");

            } else {
                sendResponse(exchange, 400, "Unsupported report type.");
                return;
            }

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (IllegalArgumentException e) {
            sendResponse(exchange, 400,
                    "Invalid date format. Use YYYY-MM-DD.");

        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to generate report.");
        }
    }

    private static void handleAdminStudySpaces(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            StudySpaceDAO dao = new StudySpaceDAO();

            List<Map<String, Object>> spaces =
                    dao.getAllStudySpacesForAdmin();

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < spaces.size(); i++) {

                Map<String, Object> space = spaces.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                        .append("\"spaceID\":")
                        .append(space.get("spaceID"))
                        .append(",\"branchID\":")
                        .append(space.get("branchID"))
                        .append(",\"branchName\":\"")
                        .append(jsonEscape(String.valueOf(
                                space.get("branchName"))))
                        .append("\",\"spaceType\":\"")
                        .append(jsonEscape(String.valueOf(
                                space.get("spaceType"))))
                        .append("\",\"capacity\":")
                        .append(space.get("capacity"))
                        .append(",\"hourlyRate\":")
                        .append(space.get("hourlyRate"))
                        .append(",\"discountPercent\":")
                        .append(space.get("discountPercent"))
                        .append(",\"amenities\":\"")
                        .append(jsonEscape(String.valueOf(
                                space.get("amenities"))))
                        .append("\",\"spaceStatus\":\"")
                        .append(jsonEscape(String.valueOf(
                                space.get("spaceStatus"))))
                        .append("\"}");
            }

            json.append("]");

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            sendResponse(exchange, 200, json.toString());

        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500,
                    "Unable to retrieve admin study spaces.");
        }
    }


    private static void handleAddStudySpace(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> data = parseFormData(requestBody);

            int branchID = Integer.parseInt(data.get("branchID"));
            String spaceType = data.get("spaceType");
            int capacity = Integer.parseInt(data.get("capacity"));

            java.math.BigDecimal hourlyRate =
                    new java.math.BigDecimal(data.get("hourlyRate"));

            java.math.BigDecimal discountPercent =
                    new java.math.BigDecimal(data.get("discountPercent"));

            String amenities = data.get("amenities");
            String spaceStatus = data.get("spaceStatus");

            if (branchID <= 0 || capacity <= 0 ||
                    hourlyRate.compareTo(java.math.BigDecimal.ZERO) < 0 ||
                    discountPercent.compareTo(java.math.BigDecimal.ZERO) < 0 ||
                    discountPercent.compareTo(new java.math.BigDecimal("100")) > 0 ||
                    spaceType == null || spaceType.isBlank() ||
                    spaceStatus == null || spaceStatus.isBlank()) {

                sendResponse(exchange, 400,
                        "Invalid study space information.");
                return;
            }

            if (!spaceStatus.equals("Available") &&
                    !spaceStatus.equals("Occupied") &&
                    !spaceStatus.equals("Under Maintenance")) {

                sendResponse(exchange, 400, "Invalid space status.");
                return;
            }

            StudySpaceDAO dao = new StudySpaceDAO();

            int spaceID = dao.addStudySpace(
                    branchID,
                    spaceType,
                    capacity,
                    hourlyRate,
                    discountPercent,
                    amenities,
                    spaceStatus
            );

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json; charset=UTF-8"
            );

            if (spaceID > 0) {
                sendResponse(exchange, 200,
                        "{\"success\":true,\"spaceID\":" + spaceID +
                                ",\"message\":\"Study space added successfully.\"}");
            } else {
                sendResponse(exchange, 500,
                        "{\"success\":false,\"message\":\"Failed to add study space.\"}");
            }

        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "Invalid numeric information.");
        } catch (Exception e) {
            e.printStackTrace();
            sendResponse(exchange, 500, "Unable to add study space.");
        }
    }

    private static void handleCancelReservation(HttpExchange exchange)
            throws IOException {

        addCorsHeaders(exchange);

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendResponse(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Map<String, String> data = parseFormData(requestBody);

            int bookingID = Integer.parseInt(data.get("bookingID"));
            int customerID = Integer.parseInt(data.get("customerID"));

            ReservationDAO reservationDAO = new ReservationDAO();

            boolean cancelled = reservationDAO.cancelReservation(
                    bookingID, customerID
            );

            if (cancelled) {
                sendResponse(exchange, 200,
                        "{\"success\":true,\"message\":\"Reservation cancelled successfully.\"}");
            } else {
                sendResponse(exchange, 400,
                        "{\"success\":false,\"message\":\"Reservation cannot be cancelled.\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();

            sendResponse(exchange, 500,
                    "{\"success\":false,\"message\":\"An error occurred while cancelling the reservation.\"}");
        }
    }

}
