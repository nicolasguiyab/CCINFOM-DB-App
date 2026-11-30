
document.addEventListener("DOMContentLoaded", () => {

    loadDashboard();

    async function loadDashboard() {

        try {
            const response = await fetch(
                "http://localhost:8080/api/admin-dashboard"
            );

            if (!response.ok) {
                throw new Error("Failed to retrieve dashboard data.");
            }

            const data = await response.json();

            // Update summary cards
            document.getElementById("totalReservations").textContent =
                Number(data.totalReservations || 0).toLocaleString();

            document.getElementById("totalCustomers").textContent =
                Number(data.totalCustomers || 0).toLocaleString();

            document.getElementById("availableSpaces").textContent =
                Number(data.availableSpaces || 0).toLocaleString();

            document.getElementById("totalRevenue").textContent =
                "₱" + Number(data.totalRevenue || 0).toLocaleString(
                    "en-PH",
                    {
                        minimumFractionDigits: 2,
                        maximumFractionDigits: 2
                    }
                );

            // Update recent reservations
            const tableBody =
                document.getElementById("recentReservations");

            tableBody.innerHTML = "";

            if (!data.recentReservations ||
                data.recentReservations.length === 0) {

                tableBody.innerHTML = `
                    <tr>
                        <td colspan="4">No reservations found.</td>
                    </tr>
                `;

                return;
            }

            data.recentReservations.forEach(reservation => {

                const row = document.createElement("tr");

                const bookingID = document.createElement("td");
                bookingID.textContent = "#" + reservation.bookingID;

                const customerID = document.createElement("td");
                customerID.textContent = reservation.customerID;

                const bookingDate = document.createElement("td");
                bookingDate.textContent = reservation.bookingDate;

                const status = document.createElement("td");
                status.textContent = reservation.status;

                row.appendChild(bookingID);
                row.appendChild(customerID);
                row.appendChild(bookingDate);
                row.appendChild(status);

                tableBody.appendChild(row);
            });

        } catch (error) {
            console.error("Dashboard error:", error);

            document.getElementById("recentReservations").innerHTML = `
                <tr>
                    <td colspan="4">Unable to load dashboard data.</td>
                </tr>
            `;
        }
    }

    // Logout placeholder; session logout will be implemented later.
    document.getElementById("logoutButton").addEventListener("click", () => {
        alert("Admin logout will be connected when session authentication is implemented.");
    });

});
