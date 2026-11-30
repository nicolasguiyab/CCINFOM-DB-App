
const API_URL = "http://localhost:8080/api/admin-study-spaces";

document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("searchSpace");
    const addSpaceButton = document.getElementById("addSpaceButton");
    const addSpaceForm = document.getElementById("addSpaceForm");
    const cancelAddSpace = document.getElementById("cancelAddSpace");
    const studySpaceForm = document.getElementById("studySpaceForm");

    loadStudySpaces();

    searchInput.addEventListener("input", () => {
        const searchValue = searchInput.value.toLowerCase();

        const rows = document.querySelectorAll("#spaceTableBody tr");

        rows.forEach(row => {
            row.style.display = row.textContent
                .toLowerCase()
                .includes(searchValue) ? "" : "none";
        });
    });

    addSpaceButton.addEventListener("click", () => {
        addSpaceForm.style.display = "block";
        loadBranches();
    });

    cancelAddSpace.addEventListener("click", () => {
        addSpaceForm.style.display = "none";
        studySpaceForm.reset();
    });

    studySpaceForm.addEventListener("submit", addStudySpace);
});


// LOAD ALL STUDY SPACES
async function loadStudySpaces() {
    const tableBody = document.getElementById("spaceTableBody");

    try {
        const response = await fetch(API_URL);

        if (!response.ok) {
            throw new Error("Unable to retrieve study spaces.");
        }

        const spaces = await response.json();

        displayStudySpaces(spaces);

    } catch (error) {
        console.error("Error loading study spaces:", error);

        tableBody.innerHTML = `
            <tr>
                <td colspan="9">
                    Failed to load study spaces.
                </td>
            </tr>
        `;
    }
}


// DISPLAY STUDY SPACES
function displayStudySpaces(spaces) {
    const tableBody = document.getElementById("spaceTableBody");

    tableBody.innerHTML = "";

    if (spaces.length === 0) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="9">No study spaces found.</td>
            </tr>
        `;
        return;
    }

    spaces.forEach(space => {
        const row = document.createElement("tr");

        const values = [
            space.spaceID,
            `${space.branchName} (ID: ${space.branchID})`,
            space.spaceType,
            space.capacity,
            `₱${Number(space.hourlyRate ?? 0).toFixed(2)}`,
            `${Number(space.discountPercent ?? 0).toFixed(2)}%`,
            space.amenities ?? "",
            space.spaceStatus,
            "Actions coming soon"
        ];

        values.forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        tableBody.appendChild(row);
    });
}


// LOAD BRANCHES
async function loadBranches() {
    const branchSelect = document.getElementById("branchID");

    branchSelect.innerHTML =
        '<option value="">Loading branches...</option>';

    try {
        const response = await fetch(
            "http://localhost:8080/api/branches"
        );

        if (!response.ok) {
            throw new Error("Unable to load branches.");
        }

        const branches = await response.json();

        branchSelect.innerHTML =
            '<option value="">Select Branch</option>';

        branches.forEach(branch => {
            const option = document.createElement("option");

            option.value = branch.branchID;
            option.textContent =
                `${branch.branchName} - ${branch.city}`;

            branchSelect.appendChild(option);
        });

        console.log("Branches loaded:", branches);

    } catch (error) {
        console.error("Branch loading error:", error);

        branchSelect.innerHTML =
            '<option value="">Failed to load branches</option>';
    }
}


// ADD STUDY SPACE
async function addStudySpace(event) {
    event.preventDefault();

    const form = document.getElementById("studySpaceForm");
    const formData = new FormData(form);

    const data = new URLSearchParams();

    for (const [key, value] of formData.entries()) {
        data.append(key, value);
    }

    try {
        const response = await fetch(
            "http://localhost:8080/api/admin-add-study-space",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: data.toString()
            }
        );

        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(
                result.message || "Failed to add study space."
            );
        }

        alert(
            "Study space added successfully! Space ID: " +
            result.spaceID
        );

        form.reset();

        document.getElementById("addSpaceForm").style.display = "none";

        loadStudySpaces();

    } catch (error) {
        console.error("Add study space error:", error);
        alert(error.message);
    }
}
