
const API_URL = "http://localhost:8080/api/admin-reports";

document.addEventListener("DOMContentLoaded", () => {
    const generateButton = document.getElementById("generateReportButton");
    const exportExcelButton = document.getElementById("exportExcelButton");
    const exportPDFButton = document.getElementById("exportPDFButton");

    generateButton.addEventListener("click", generateReport);
    exportExcelButton.addEventListener("click", exportReportToExcel);
    exportPDFButton.addEventListener("click", exportReportToPDF);

    const reportType = document.getElementById("reportType");
    const startDate = document.getElementById("startDate");
    const endDate = document.getElementById("endDate");

    function updateDateFields() {
        const isSpaceReport = reportType.value === "space";

        startDate.disabled = isSpaceReport;
        endDate.disabled = isSpaceReport;

        if (isSpaceReport) {
            startDate.value = "";
            endDate.value = "";
        }
    }

    reportType.addEventListener("change", updateDateFields);

// Run once when the page loads
    updateDateFields();
});

async function generateReport() {
    const reportType = document.getElementById("reportType").value;
    const startDate = document.getElementById("startDate").value;
    const endDate = document.getElementById("endDate").value;

    if (reportType !== "space" && (!startDate || !endDate)) {
        alert("Please select both a start date and an end date.");
        return;
    }

    if (reportType !== "space" && endDate < startDate) {
        alert("End date cannot be earlier than the start date.");
        return;
    }

    if (endDate < startDate) {
        alert("End date cannot be earlier than the start date.");
        return;
    }

    if (!["reservation", "revenue", "customer", "space"].includes(reportType)) {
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
        } else if (reportType === "revenue") {
            displayRevenueReport(report);
        } else if (reportType === "customer") {
            displayCustomerReport(report);
        } else if (reportType === "space") {
            displayStudySpaceReport(report);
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


document.addEventListener("DOMContentLoaded", () => {
    const exportExcelButton = document.getElementById("exportExcelButton");

    exportExcelButton.addEventListener("click", exportReportToCSV);
});

function exportReportToExcel() {
    const tableBody = document.getElementById("reportTableBody");
    const table = tableBody ? tableBody.closest("table") : null;

    if (!table) {
        alert("No report table found.");
        return;
    }

    if (!tableBody || tableBody.rows.length === 0 ||
        tableBody.rows[0].cells.length === 1) {
        alert("Please generate a report before exporting.");
        return;
    }

    if (typeof XLSX === "undefined") {
        alert("Excel library failed to load. Please check your internet connection.");
        return;
    }

    const workbook = XLSX.utils.book_new();
    const worksheet = XLSX.utils.table_to_sheet(table);

    // Set column widths
    const columnCount = worksheet["!ref"]
        ? XLSX.utils.decode_range(worksheet["!ref"]).e.c + 1
        : 1;

    worksheet["!cols"] = Array.from(
        { length: columnCount },
        () => ({ wch: 20 })
    );

    XLSX.utils.book_append_sheet(workbook, worksheet, "Report");

    const reportTitle = document.getElementById("reportTitle")
        .textContent.trim()
        .replace(/[^a-z0-9]/gi, "_");

    XLSX.writeFile(workbook, `${reportTitle}.xlsx`);
}


function exportReportToPDF() {
    const reportTitle = document.getElementById("reportTitle").textContent;
    const table = document.querySelector(".table-container table");

    if (!table || !table.querySelector("tbody tr")) {
        alert("Generate a report before exporting.");
        return;
    }

    const startDate = document.getElementById("startDate").value;
    const endDate = document.getElementById("endDate").value;

    const summaryCards = document.querySelectorAll(".report-cards .dashboard-card");

    let summaryHTML = "";

    summaryCards.forEach(card => {
        const label = card.querySelector("h3").textContent;
        const value = card.querySelector("p").textContent;

        summaryHTML += `
            <div class="summary-card">
                <strong>${label}</strong>
                <p>${value}</p>
            </div>
        `;
    });

    const printWindow = window.open("", "_blank");

    if (!printWindow) {
        alert("Please allow pop-ups to export the PDF.");
        return;
    }

    printWindow.document.write(`
        <!DOCTYPE html>
        <html>
        <head>
            <title>${reportTitle}</title>

            <style>
                body {
                    font-family: Arial, sans-serif;
                    padding: 30px;
                    color: #222;
                }

                h1 {
                    margin-bottom: 5px;
                }

                .date-range {
                    color: #666;
                    margin-bottom: 25px;
                }

                .summary {
                    display: grid;
                    grid-template-columns: repeat(4, 1fr);
                    gap: 12px;
                    margin-bottom: 30px;
                }

                .summary-card {
                    border: 1px solid #ddd;
                    padding: 12px;
                    border-radius: 6px;
                }

                .summary-card p {
                    font-size: 18px;
                    font-weight: bold;
                }

                table {
                    width: 100%;
                    border-collapse: collapse;
                    font-size: 11px;
                }

                th, td {
                    border: 1px solid #ddd;
                    padding: 8px;
                    text-align: left;
                    overflow-wrap: anywhere;
                }

                th {
                    background: #eee;
                }

                @media print {
                    body {
                        padding: 0;
                    }
                }
            </style>
        </head>

        <body>
            <h1>StudyHub - ${reportTitle}</h1>

            <p class="date-range">
                Date Range: ${startDate} to ${endDate}
            </p>

            <div class="summary">
                ${summaryHTML}
            </div>

            ${table.outerHTML}
        </body>
        </html>
    `);

    printWindow.document.close();

    printWindow.onload = () => {
        printWindow.focus();
        printWindow.print();
    };
}

// CUSTOMER ACTIVITY REPORT
function displayCustomerReport(report) {

    // Update summary labels
    document.getElementById("totalRecordsLabel").textContent =
        "Total Customers";

    document.getElementById("completedRecordsLabel").textContent =
        "Student Customers";

    document.getElementById("pendingRecordsLabel").textContent =
        "Regular Customers";

    document.getElementById("totalAmountLabel").textContent =
        "Total Reservations";

    // Update summary values
    document.getElementById("totalRecords").textContent =
        report.totalCustomers ?? 0;

    document.getElementById("completedRecords").textContent =
        report.studentCustomers ?? 0;

    document.getElementById("pendingRecords").textContent =
        report.regularCustomers ?? 0;

    document.getElementById("totalAmount").textContent =
        report.totalReservations ?? 0;

    document.getElementById("reportTitle").textContent =
        "Customer Activity Report";

    // Update table headers
    const tableBody = document.getElementById("reportTableBody");
    const tableHeader = document.querySelector("#reportTableHead tr");

    tableHeader.innerHTML = `
        <th>Customer ID</th>
        <th>Student ID</th>
        <th>Customer Name</th>
        <th>Email</th>
        <th>Mobile Number</th>
        <th>University</th>
        <th>Customer Type</th>
        <th>Reservations</th>
        <th>Last Booking Date</th>
    `;

    tableBody.innerHTML = "";

    const customers = report.customers ?? [];

    if (customers.length === 0) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="9">
                    No customer activity found for this date range.
                </td>
            </tr>
        `;
        return;
    }

    customers.forEach(customer => {

        const row = document.createElement("tr");

        const values = [
            customer.customerID,
            customer.studentID,
            `${customer.firstName} ${customer.lastName}`,
            customer.email,
            customer.mobileNumber,
            customer.university,
            customer.customerType,
            customer.reservationCount,
            customer.lastBookingDate
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value ?? "";
            row.appendChild(cell);
        });

        tableBody.appendChild(row);
    });
}


// STUDY SPACE REPORT
function displayStudySpaceReport(report) {

    // Update summary labels
    document.getElementById("totalRecordsLabel").textContent =
        "Total Spaces";

    document.getElementById("completedRecordsLabel").textContent =
        "Available Spaces";

    document.getElementById("pendingRecordsLabel").textContent =
        "Occupied Spaces";

    document.getElementById("totalAmountLabel").textContent =
        "Under Maintenance";

    // Update summary values
    document.getElementById("totalRecords").textContent =
        report.totalSpaces ?? 0;

    document.getElementById("completedRecords").textContent =
        report.availableSpaces ?? 0;

    document.getElementById("pendingRecords").textContent =
        report.occupiedSpaces ?? 0;

    document.getElementById("totalAmount").textContent =
        report.maintenanceSpaces ?? 0;

    document.getElementById("reportTitle").textContent =
        "Study Space Report";

    // Update table headers
    const tableBody = document.getElementById("reportTableBody");
    const tableHeader = document.querySelector("#reportTableHead tr");

    tableHeader.innerHTML = `
        <th>Space ID</th>
        <th>Branch ID</th>
        <th>Space Type</th>
        <th>Capacity</th>
        <th>Hourly Rate</th>
        <th>Discount (%)</th>
        <th>Amenities</th>
        <th>Status</th>
    `;

    tableBody.innerHTML = "";

    const spaces = report.spaces ?? [];

    if (spaces.length === 0) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="8">
                    No study spaces found.
                </td>
            </tr>
        `;
        return;
    }

    spaces.forEach(space => {

        const row = document.createElement("tr");

        const values = [
            space.spaceID,
            space.branchID,
            space.spaceType,
            space.capacity,
            formatCurrency(space.hourlyRate),
            Number(space.discountPercent ?? 0).toFixed(2) + "%",
            space.amenities,
            space.spaceStatus
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value ?? "";
            row.appendChild(cell);
        });

        tableBody.appendChild(row);
    });
}

