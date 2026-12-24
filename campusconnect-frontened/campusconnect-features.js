
const CC_API = "http://127.0.0.1:8080";

const CC_MOODS = ["😊", "😐", "😔", "😡", "😴", "🤩"];

let ccMoodYear = new Date().getFullYear();
let ccMoodMonth = new Date().getMonth() + 1;
let ccSelectedMoodDate = localDateString(new Date());

function localDateString(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function ccSetText(id, value) {
    const element = document.getElementById(id);
    if (element) {
        element.textContent =
            value === null || value === undefined || value === ""
                ? "Not provided"
                : value;
    }
}

async function ccFetch(url, options = {}) {
    const response = await fetch(CC_API + url, {
        credentials: "include",
        ...options
    });

    let data = null;

    try {
        data = await response.json();
    } catch {
        data = null;
    }

    if (!response.ok) {
        throw new Error(
            data?.message || `Request failed (${response.status})`
        );
    }

    return data;
}

/* =========================
   PROFILE
========================= */

async function ccLoadProfile() {
    try {
        const student = await ccFetch("/api/auth/me");

        const fullName =
            `${student.firstName || ""} ${student.lastName || ""}`.trim();

        ccSetText("profileName", fullName || "Student");
        ccSetText("profileFirstName", student.firstName);
        ccSetText("profileLastName", student.lastName);
        ccSetText("profileEmail", student.email);
        ccSetText("profileEmail2", student.email);
        ccSetText("profileDept", student.department);
        ccSetText("profileDept2", student.department);
        ccSetText("profileYear", student.year);
        ccSetText("profileYear2", student.year);
        ccSetText(
            "profileInterests",
            student.interests || "No interests added yet"
        );

        const initial = document.getElementById("profileInitial");
        if (initial) {
            initial.textContent =
                (student.firstName || "S").charAt(0).toUpperCase();
        }

        await ccLoadProfileCounts();
        await ccLoadMoodCalendar();

    } catch (error) {
        console.error("Profile loading error:", error);

        const message = document.getElementById("profileMessage");
        if (message) {
            message.textContent =
                error.message + ". Please log in and refresh the page.";
        }
    }
}

/* =========================
   PERSONAL REPORT COUNTS
========================= */

async function ccLoadProfileCounts() {
    try {
        const reports = await ccFetch("/api/reports/my");

        const total = reports.length;

        const pending = reports.filter(report =>
            ["SUBMITTED", "IN_PROGRESS", "RESOLUTION_REQUESTED"]
                .includes(report.status)
        ).length;

        const resolved = reports.filter(
            report => report.status === "RESOLVED"
        ).length;

        ccSetText("profileReportCount", total);
        ccSetText("profileTotalReports", total);
        ccSetText("profilePendingReports", pending);
        ccSetText("profileResolvedReports", resolved);

    } catch (error) {
        console.error("Profile report count error:", error);
    }
}

/* =========================
   MOOD CALENDAR
========================= */

async function ccLoadMoodCalendar() {
    const calendar = document.getElementById("moodCalendar");
    if (!calendar) return;

    const monthLabel = document.getElementById("moodCalendarMonth");

    try {
        const entries = await ccFetch(
            `/api/moods/month?year=${ccMoodYear}&month=${ccMoodMonth}`
        );

        const moodMap = {};

        entries.forEach(entry => {
            moodMap[entry.date] = entry.emoji;
        });

        if (monthLabel) {
            monthLabel.textContent = new Date(
                ccMoodYear,
                ccMoodMonth - 1,
                1
            ).toLocaleDateString("en-US", {
                month: "long",
                year: "numeric"
            });
        }

        const firstDay = new Date(
            ccMoodYear,
            ccMoodMonth - 1,
            1
        ).getDay();

        const daysInMonth = new Date(
            ccMoodYear,
            ccMoodMonth,
            0
        ).getDate();

        let html = `
            <div class="cc-weekdays">
                ${["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"]
                    .map(day => `<div>${day}</div>`).join("")}
            </div>
            <div class="cc-days">
        `;

        for (let i = 0; i < firstDay; i++) {
            html += `<div class="cc-day cc-empty"></div>`;
        }

        for (let day = 1; day <= daysInMonth; day++) {
            const date =
                `${ccMoodYear}-${String(ccMoodMonth).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

            const selected = date === ccSelectedMoodDate ? "cc-selected" : "";
            const emoji = moodMap[date] || "";

            html += `
                <button type="button"
                    class="cc-day ${selected}"
                    data-mood-date="${date}">
                    <span>${day}</span>
                    <strong>${emoji}</strong>
                </button>
            `;
        }

        html += "</div>";
        calendar.innerHTML = html;

        calendar.querySelectorAll("[data-mood-date]").forEach(button => {
            button.addEventListener("click", () => {
                ccSelectedMoodDate = button.dataset.moodDate;
                ccLoadMoodCalendar();
                ccUpdateSelectedDate();
            });
        });

        ccUpdateSelectedDate();

    } catch (error) {
        console.error("Mood calendar loading error:", error);
        calendar.textContent =
            "Unable to load moods. Please check your login.";
    }
}

function ccUpdateSelectedDate() {
    ccSetText("selectedMoodDate", ccSelectedMoodDate);
}

async function ccSaveMood(emoji) {
    const message = document.getElementById("moodSaveMessage");

    try {
        await ccFetch("/api/moods", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                date: ccSelectedMoodDate,
                emoji: emoji
            })
        });

        if (message) {
            message.textContent = "Mood saved successfully!";
        }

        await ccLoadMoodCalendar();

    } catch (error) {
        if (message) {
            message.textContent = error.message;
        }

        console.error("Mood save error:", error);
    }
}

function ccSetupMoodCalendar() {
    const previous = document.getElementById("previousMoodMonth");
    const next = document.getElementById("nextMoodMonth");
    const options = document.getElementById("calendarMoodOptions");

    if (previous) {
        previous.addEventListener("click", () => {
            ccMoodMonth--;

            if (ccMoodMonth < 1) {
                ccMoodMonth = 12;
                ccMoodYear--;
            }

            ccLoadMoodCalendar();
        });
    }

    if (next) {
        next.addEventListener("click", () => {
            ccMoodMonth++;

            if (ccMoodMonth > 12) {
                ccMoodMonth = 1;
                ccMoodYear++;
            }

            ccLoadMoodCalendar();
        });
    }

    if (options) {
        options.innerHTML = CC_MOODS.map(emoji => `
            <button type="button"
                class="cc-mood-option"
                data-mood-emoji="${emoji}">
                ${emoji}
            </button>
        `).join("");

        options.querySelectorAll("[data-mood-emoji]").forEach(button => {
            button.addEventListener("click", () => {
                ccSaveMood(button.dataset.moodEmoji);
            });
        });
    }

    ccUpdateSelectedDate();
}

/* =========================
   COMMUNITY REPORTS
========================= */

async function ccLoadCommunityReports(filter = "ALL") {
    const container = document.getElementById("communityReportList");
    if (!container) return;

    container.innerHTML = "<p>Loading community reports...</p>";

    try {
        const reports = await ccFetch(
            `/api/reports/community?filter=${encodeURIComponent(filter)}`
        );

        if (!reports.length) {
            container.innerHTML =
                "<p>No reports found in this category.</p>";
            return;
        }

        container.innerHTML = reports.map(report => {
            const reporter = report.anonymous
                ? "Anonymous"
                : (report.reporterName || "Student");

            const created = report.createdAt
                ? new Date(report.createdAt).toLocaleString()
                : "";

            return `
                <article class="cc-report-card">
                    <div class="cc-report-top">
                        <span class="cc-category">
                            ${ccEscape(report.category)}
                        </span>
                        <span class="cc-status">
                            ${ccEscape(report.status)}
                        </span>
                    </div>

                    <h3>${ccEscape(report.title)}</h3>

                    <p>${ccEscape(report.description)}</p>

                    <div class="cc-report-meta">
                        <span>Reported by: ${ccEscape(reporter)}</span>
                        <span>${ccEscape(created)}</span>
                    </div>
                </article>
            `;
        }).join("");

    } catch (error) {
        console.error("Community reports error:", error);
        container.innerHTML =
            `<p>${ccEscape(error.message)}. Please log in and try again.</p>`;
    }
}

function ccEscape(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}

function ccSetupCommunityTabs() {
    const tabs = document.querySelectorAll("[data-community-filter]");

    tabs.forEach(tab => {
        tab.addEventListener("click", () => {
            tabs.forEach(item => item.classList.remove("active"));
            tab.classList.add("active");

            ccLoadCommunityReports(tab.dataset.communityFilter);
        });
    });

    if (document.getElementById("communityReportList")) {
        ccLoadCommunityReports("ALL");
    }
}

/* =========================
   DASHBOARD REPORT COUNTS
========================= */

async function ccLoadDashboardCounts() {
    const dashboard = document.getElementById("ccDashboardCounts");
    if (!dashboard) return;

    try {
        const reports = await ccFetch("/api/reports/my");

        const total = reports.length;

        const pending = reports.filter(report =>
            ["SUBMITTED", "IN_PROGRESS", "RESOLUTION_REQUESTED"]
                .includes(report.status)
        ).length;

        const resolved = reports.filter(
            report => report.status === "RESOLVED"
        ).length;

        dashboard.innerHTML = `
            <div class="cc-stat">
                <strong>${total}</strong>
                <span>My Reports</span>
            </div>
            <div class="cc-stat">
                <strong>${pending}</strong>
                <span>Pending</span>
            </div>
            <div class="cc-stat">
                <strong>${resolved}</strong>
                <span>Resolved</span>
            </div>
        `;

    } catch (error) {
        console.error("Dashboard count error:", error);
        dashboard.textContent = error.message;
    }
}

/* =========================
   PAGE INITIALIZATION
========================= */

document.addEventListener("DOMContentLoaded", () => {
    if (document.getElementById("moodCalendar")) {
        ccSetupMoodCalendar();
        ccLoadProfile();
    }

    if (document.getElementById("communityReportList")) {
        ccSetupCommunityTabs();
    }

    if (document.getElementById("ccDashboardCounts")) {
        ccLoadDashboardCounts();
    }
});
