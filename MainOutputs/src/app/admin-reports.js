
const API_URL = "http://localhost:8080/api/admin-reports";

document.addEventListener("DOMContentLoaded", () => {
    const generateButton = document.getElementById("generateReportButton");

    generateButton.addEventListener("click", generateReport);
});

async function generateReport() {
    const reportType = document.getElementById("reportType").value;
    const startDate = document.getElementById("startDate").value;
    const endDate = document.getElementById("endDate").value;

    if (!startDate || !endDate) {
        alert("Please select both a start date and an end date.");
        return;
    }

    if (endDate < startDate) {
        alert("End date cannot be earlier than the start date.");
        return;
    }

    if (reportType !== "reservation" && reportType !== "revenue") {
        alert("Please select a valid report type.");
        return;
    }

    try {
        const params = new URLSearchParams({
            reportType: reportType,
            startDate: startDate,
            endDate: endDate
        });

        const response = await fetch(`${API_URL}?${params}`);

        if (!response.ok) {
            throw new Error(await response.text());
        }

        const report = await response.json();

        if (reportType === "reservation") {
            displayReservationReport(report);
        } else {
            displayRevenueReport(report);
        }

    } catch (error) {
        console.error("Report error:", error);
        alert("Unable to generate report. Please check your backend connection.");
    }
}

// RESERVATION REPORT
function displayReservationReport(report) {
    document.getElementById("totalRecords").textContent =
        report.totalRecords ?? 0;

    document.getElementById("completedRecords").textContent =
        report.completed ?? 0;

    document.getElementById("pendingRecords").textContent =
        report.pending ?? 0;

    document.getElementById("totalAmount").textContent =
        formatCurrency(report.totalAmount);

    document.getElementById("reportTitle").textContent =
        "Reservation Report";

    document.getElementById("totalRecordsLabel").textContent = "Total Reservations";
    document.getElementById("completedRecordsLabel").textContent = "Completed";
    document.getElementById("pendingRecordsLabel").textContent = "Pending";
    document.getElementById("totalAmountLabel").textContent = "Total Amount";

    const tableBody = document.getElementById("reportTableBody");
    const tableHeader = document.querySelector("#reportTableHead tr");

    tableHeader.innerHTML = `
        <th>Booking ID</th>
        <th>Customer ID</th>
        <th>Booking Date</th>
        <th>Status</th>
        <th>Payment Status</th>
        <th>Total Price</th>
    `;

    tableBody.innerHTML = "";

    const reservations = report.reservations ?? [];

    if (reservations.length === 0) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="6">No reservations found for this date range.</td>
            </tr>
        `;
        return;
    }

    reservations.forEach(reservation => {
        const row = document.createElement("tr");

        const values = [
            reservation.bookingID,
            reservation.customerID,
            reservation.bookingDate,
            reservation.status,
            reservation.paymentStatus,
            formatCurrency(reservation.totalPrice)
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value ?? "";
            row.appendChild(cell);
        });

        tableBody.appendChild(row);
    });
}

// REVENUE REPORT
function displayRevenueReport(report) {
    document.getElementById("totalRecords").textContent =
        report.totalRecords ?? 0;

    document.getElementById("completedRecords").textContent =
        formatCurrency(report.totalIncome);

    document.getElementById("pendingRecords").textContent =
        formatCurrency(report.totalExpenses);

    document.getElementById("totalAmount").textContent =
        formatCurrency(report.netIncome);

    document.getElementById("reportTitle").textContent =
        "Revenue Report";

    document.getElementById("totalRecordsLabel").textContent = "Total Transactions";
    document.getElementById("completedRecordsLabel").textContent = "Total Income";
    document.getElementById("pendingRecordsLabel").textContent = "Total Expenses";
    document.getElementById("totalAmountLabel").textContent = "Net Income";

    const tableBody = document.getElementById("reportTableBody");
    const tableHeader = document.querySelector("#reportTableHead tr");

    tableHeader.innerHTML = `
        <th>Transaction ID</th>
        <th>Branch ID</th>
        <th>Booking ID</th>
        <th>Customer ID</th>
        <th>Transaction Type</th>
        <th>Expense Type</th>
        <th>Date</th>
        <th>Amount</th>
        <th>Description</th>
    `;

    tableBody.innerHTML = "";

    const transactions = report.transactions ?? [];

    if (transactions.length === 0) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="9">No financial transactions found for this date range.</td>
            </tr>
        `;
        return;
    }

    transactions.forEach(transaction => {
        const row = document.createElement("tr");

        const values = [
            transaction.expenseID,
            transaction.branchID,
            transaction.bookingID,
            transaction.customerID,
            transaction.transactionType,
            transaction.expenseType,
            transaction.expenseDate,
            formatCurrency(transaction.amount),
            transaction.description
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value ?? "";
            row.appendChild(cell);
        });

        tableBody.appendChild(row);
    });
}

// CURRENCY FORMATTER
function formatCurrency(amount) {
    return "₱" + Number(amount ?? 0).toLocaleString("en-PH", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}
