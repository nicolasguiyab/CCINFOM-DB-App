
document.addEventListener("DOMContentLoaded", () => {

    const customerID = localStorage.getItem("customerID");

    const customerName = document.getElementById("customerName");
    const tableBody = document.getElementById("reservationTableBody");

    const upcomingTitle = document.getElementById("upcomingTitle");
    const upcomingDetails = document.getElementById("upcomingDetails");
    const upcomingBadges = document.getElementById("upcomingBadges");
    const upcomingPayButton = document.getElementById("upcomingPayButton");

    if (!customerID) {
        alert("Please log in first.");
        window.location.href = "login.html";
        return;
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, character => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[character]);
    }

    function formatDate(dateString) {
        const [year, month, day] = dateString.split("-").map(Number);

        return new Date(year, month - 1, day).toLocaleDateString(
            "en-US",
            {
                month: "short",
                day: "numeric",
                year: "numeric"
            }
        );
    }

    function formatTime(timeString) {
        const [hours, minutes] = timeString.split(":").map(Number);

        const date = new Date();
        date.setHours(hours, minutes, 0, 0);

        return date.toLocaleTimeString("en-US", {
            hour: "numeric",
            minute: "2-digit"
        });
    }

    function isPastDate(dateString) {
        const [year, month, day] = dateString.split("-").map(Number);

        const bookingDay = new Date(year, month - 1, day);
        const today = new Date();

        today.setHours(0, 0, 0, 0);

        return bookingDay < today;
    }

    function getBookingStatus(reservation) {

        if (isPastDate(reservation.bookingDate)) {
            return "Expired";
        }

        return reservation.bookingStatus;
    }

    function getBookingBadge(status) {

        if (status === "Expired" || status === "Cancelled") {
            return "badge badge-warning";
        }

        if (status === "Completed") {
            return "badge badge-success";
        }

        return "badge badge-info";
    }

    function getPaymentBadge(status) {

        if (status === "Paid") {
            return "badge badge-success";
        }

        if (status === "Refunded") {
            return "badge badge-info";
        }

        return "badge badge-warning";
    }

    function renderReservations(reservations) {

        if (!reservations.length) {

            tableBody.innerHTML = `
                <tr>
                    <td colspan="8">
                        You don't have any reservations yet.
                        <a href="reservation.html">Book a study space.</a>
                    </td>
                </tr>
            `;

            upcomingTitle.textContent = "No upcoming reservations";
            upcomingDetails.textContent =
                "Book a study space to see your upcoming reservations here.";

            upcomingBadges.innerHTML = "";
            upcomingPayButton.hidden = true;

            return;
        }

        // Display all reservations in the table
        tableBody.innerHTML = reservations.map(reservation => {

            const bookingStatus = getBookingStatus(reservation);
            const paymentStatus = reservation.paymentStatus;

            const date = formatDate(reservation.bookingDate);
            const start = formatTime(reservation.startTime);
            const end = formatTime(reservation.endTime);

            const bookingID = escapeHTML(reservation.bookingID);

            const canPay =
                !isPastDate(reservation.bookingDate) &&
                paymentStatus === "Unpaid" &&
                bookingStatus !== "Cancelled";

            return `
                <tr>
                    <td>#RES-${bookingID}</td>

                    <td>${escapeHTML(reservation.branchName)}</td>

                    <td>${escapeHTML(reservation.spaceType)}</td>

                    <td>${date} (${start} – ${end})</td>

                    <td>₱${Number(reservation.totalPrice).toFixed(2)}</td>

                    <td>
                        <span class="${getBookingBadge(bookingStatus)}">
                            ${escapeHTML(bookingStatus)}
                        </span>
                    </td>

                    <td>
                        <span class="${getPaymentBadge(paymentStatus)}">
                            ${escapeHTML(paymentStatus)}
                        </span>
                    </td>

                    <td>
    ${
                canPay
                    ? `<a href="payment.html?bookingID=${encodeURIComponent(bookingID)}"
                  class="btn btn-sm btn-primary">
                  Pay Online
               </a>`
                    : ''
            }

    ${
                ["pending", "confirmed"].includes(
                    String(bookingStatus).toLowerCase()
                )
                    ? `<button
                    type="button"
                    class="btn btn-sm btn-danger cancel-reservation-btn"
                    data-booking-id="${bookingID}">
                    Cancel
               </button>`
                    : ''
            }

    ${
                !canPay &&
                !["pending", "confirmed"].includes(
                    String(bookingStatus).toLowerCase()
                )
                    ? '<span class="muted">—</span>'
                    : ''
            }
</td>
                </tr>
            `;

        }).join("");

        // Cancel a customer's reservation
        tableBody.addEventListener("click", async (event) => {

            const button = event.target.closest(".cancel-reservation-btn");

            if (!button) {
                return;
            }

            const bookingID = button.dataset.bookingId;

            const confirmed = confirm(
                `Are you sure you want to cancel reservation #RES-${bookingID}?`
            );

            if (!confirmed) {
                return;
            }

            try {

                button.disabled = true;
                button.textContent = "Cancelling...";

                const response = await fetch(
                    "http://localhost:8080/api/cancel-reservation",
                    {
                        method: "POST",
                        headers: {
                            "Content-Type": "application/x-www-form-urlencoded"
                        },
                        body: new URLSearchParams({
                            bookingID: bookingID,
                            customerID: customerID
                        })
                    }
                );

                const result = await response.json();

                if (!response.ok || !result.success) {
                    throw new Error(
                        result.message || "Unable to cancel reservation."
                    );
                }

                alert("Reservation cancelled successfully!");

                await loadCustomerReservations();

            } catch (error) {

                console.error("Cancellation error:", error);

                alert(error.message);

                button.disabled = false;
                button.textContent = "Cancel";
            }
        });

        // Find the next upcoming reservation
        const today = new Date();
        today.setHours(0, 0, 0, 0);

        const upcoming = reservations
            .filter(reservation => {

                const status = getBookingStatus(reservation);

                const [year, month, day] =
                    reservation.bookingDate.split("-").map(Number);

                const bookingDate = new Date(year, month - 1, day);

                return bookingDate >= today &&
                    status !== "Cancelled" &&
                    status !== "Expired" &&
                    status !== "Completed";

            })
            .sort((a, b) => {

                const dateA =
                    `${a.bookingDate}T${a.startTime}`;

                const dateB =
                    `${b.bookingDate}T${b.startTime}`;

                return dateA.localeCompare(dateB);

            });

        if (!upcoming.length) {

            upcomingTitle.textContent = "No upcoming reservations";

            upcomingDetails.textContent =
                "Your previous reservations are listed below.";

            upcomingBadges.innerHTML = "";
            upcomingPayButton.hidden = true;

            return;
        }

        const nextReservation = upcoming[0];

        const bookingStatus = getBookingStatus(nextReservation);

        const paymentStatus = nextReservation.paymentStatus;

        upcomingTitle.textContent =
            `Upcoming Reservation — ${nextReservation.branchName}`;

        upcomingDetails.innerHTML = `
            ${escapeHTML(nextReservation.spaceType)}
            • ${formatDate(nextReservation.bookingDate)}
            • ${formatTime(nextReservation.startTime)}
            – ${formatTime(nextReservation.endTime)}
            • <strong>₱${Number(nextReservation.totalPrice).toFixed(2)}</strong>
        `;

        upcomingBadges.innerHTML = `
            <span class="${getBookingBadge(bookingStatus)}">
                ${escapeHTML(bookingStatus)}
            </span>

            <span class="${getPaymentBadge(paymentStatus)}">
                ${escapeHTML(paymentStatus)}
            </span>
        `;

        const canPay =
            paymentStatus === "Unpaid" &&
            bookingStatus !== "Cancelled";

        upcomingPayButton.hidden = !canPay;

        if (canPay) {
            upcomingPayButton.href =
                `payment.html?bookingID=${encodeURIComponent(nextReservation.bookingID)}`;
        }
    }

    async function loadCustomerReservations() {

        try {

            tableBody.innerHTML = `
                <tr>
                    <td colspan="8">Loading reservations...</td>
                </tr>
            `;

            const response = await fetch(
                `http://localhost:8080/api/customer-reservations?customerID=${encodeURIComponent(customerID)}`
            );

            if (!response.ok) {
                throw new Error(await response.text());
            }

            const reservations = await response.json();

            renderReservations(reservations);

        } catch (error) {

            console.error("Dashboard reservation error:", error);

            tableBody.innerHTML = `
                <tr>
                    <td colspan="8">
                        Unable to load your reservations.
                        Please check your server connection.
                    </td>
                </tr>
            `;

            upcomingTitle.textContent =
                "Unable to load upcoming reservations";

            upcomingDetails.textContent =
                "Please refresh the page or try again later.";
        }
    }

    loadCustomerReservations();

});
