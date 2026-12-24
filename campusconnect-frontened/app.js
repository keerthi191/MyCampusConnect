
const API = "https://campusconnect-backend-lxbi.onrender.com";

const $ = (selector) => document.querySelector(selector);


// ========================================
// COMMON MESSAGE FUNCTION
// ========================================

function showMessage(element, text, error = false) {
  if (!element) return;

  element.textContent = text;
  element.className = "message" + (error ? " error" : "");
  element.style.display = "block";
}


// ========================================
// API FUNCTION
// ========================================

async function api(path, options = {}) {
    const response = await fetch(`${API}${path}`, {
        ...options,
        credentials: "include",
        headers: {
            "Content-Type": "application/json",
            ...(options.headers || {})
        }
    });

    const text = await response.text();
    let data = {};

    try {
        data = text ? JSON.parse(text) : {};
    } catch {
        data = { message: text };
    }

    if (!response.ok) {
        throw new Error(data.message || data.error || "Request failed");
    }

    return data;
}


// ========================================
// NAVIGATION AND LOGOUT
// ========================================

function setupNavigation() {
  const container = document.querySelector(".navlinks");

  if (!container) return;

  const current = location.pathname.split("/").pop();

  const links = [
    ["dashboard.html", "Dashboard"],
    ["report.html", "Report an issue"],
    ["my-reports.html", "My reports"],
    ["community-reports.html", "Community"],
    ["profile.html", "Profile"],
    ["support.html", "Support"]
  ];

  container.innerHTML = links.map(([href, label]) =>
    `<a href="${href}" class="${current === href ? "active" : ""}">${label}</a>`
  ).join("") + `<a href="#" id="logoutLink">Log out</a>`;

  $("#logoutLink")?.addEventListener("click", async (event) => {
    event.preventDefault();

    try {
      await api("/api/auth/logout", {
        method: "POST",
        body: JSON.stringify({})
      });
    } catch (error) {
      console.warn("Logout request:", error.message);
    }

    location.href = "login.html";
  });
}


// ========================================
// LOGIN
// ========================================

function setupLogin() {
  const form = $("#loginForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    try {
      const body = Object.fromEntries(new FormData(form));

      await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(body)
      });

      showMessage(
        $("#loginMessage") || $("#formMessage"),
        "Login successful! Opening dashboard..."
      );

      setTimeout(() => {
        location.href = "dashboard.html";
      }, 1000);

    } catch (error) {
      showMessage(
        $("#loginMessage") || $("#formMessage"),
        error.message,
        true
      );
    }
  });
}


// ========================================
// REGISTRATION
// ========================================

// ========================================
// STUDENT REGISTRATION
// ========================================

function setupRegistration() {
  const form = $("#registerForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const formData = new FormData(form);

    const student = {
      firstName: formData.get("firstName")?.trim(),
      lastName: formData.get("lastName")?.trim(),
      email: formData.get("email")?.trim(),
      department: formData.get("department"),
      year: formData.get("year"),
      password: formData.get("password")
    };

    const message = $("#formMessage");

    try {
      if (student.password.length < 8) {
        throw new Error("Password must contain at least 8 characters.");
      }

      await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify(student)
      });

      showMessage(
        message,
        "Registration successful! Please login.",
        false
      );

      form.reset();

    } catch (error) {
      showMessage(message, error.message, true);
    }
  });
}


// ========================================
// FORGOT PASSWORD - VERIFY OTP
// ========================================

function setupVerifyResetOtp() {
  const form = $("#verifyOtpForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const button = form.querySelector('button[type="submit"]');

    if (button) button.disabled = true;

    try {
      const body = Object.fromEntries(new FormData(form));

      const emailInput = $("#email");

      if (emailInput) {
        body.email = emailInput.value.trim();
      }

      const result = await api("/api/auth/verify-reset-otp", {
        method: "POST",
        body: JSON.stringify(body)
      });

      showMessage(
        $("#verifyMessage"),
        result.message || "OTP verified successfully!"
      );

      if ($("#resetPasswordForm")) {
        $("#resetPasswordForm").hidden = false;
      }

    } catch (error) {
      showMessage($("#verifyMessage"), error.message, true);

    } finally {
      if (button) button.disabled = false;
    }
  });
}


// ========================================
// FORGOT PASSWORD - RESET PASSWORD
// ========================================

function setupResetPassword() {
  const form = $("#resetPasswordForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const button = form.querySelector('button[type="submit"]');

    if (button) button.disabled = true;

    try {
      const email = $("#email")?.value.trim();

      const newPassword = $("#newPassword")?.value;

      const confirmPassword = $("#confirmPassword")?.value;

      if (!email) {
        throw new Error("Please enter your registered email.");
      }

      if (!newPassword || newPassword.length < 8) {
        throw new Error("Password must contain at least 8 characters.");
      }

      if (newPassword !== confirmPassword) {
        throw new Error("Passwords do not match.");
      }

      const result = await api("/api/auth/reset-password", {
        method: "POST",
        body: JSON.stringify({
          email: email,
          newPassword: newPassword
        })
      });

      showMessage(
        $("#resetMessage"),
        result.message || "Password reset successful!"
      );

      setTimeout(() => {
        location.href = "login.html";
      }, 1500);

    } catch (error) {
      showMessage($("#resetMessage"), error.message, true);

    } finally {
      if (button) button.disabled = false;
    }
  });
}


// ========================================
// REPORT DISPLAY AND COMMUNITY VOTING
// ========================================

function renderReports(container, reports, allowVoting = false) {
  if (!container) return;

  if (!Array.isArray(reports) || reports.length === 0) {
    container.innerHTML =
      '<div class="empty">No reports to show yet.</div>';
    return;
  }

  container.innerHTML = reports.map((report) => `
    <article class="report">
      <h3>${escapeHTML(report.title)}</h3>

      <p class="muted">
        ${escapeHTML(report.description || "")}
      </p>

      <span class="tag">
        ${escapeHTML(report.category || "General")}
      </span>

      <span class="tag">
        ${escapeHTML(report.status || "SUBMITTED")}
      </span>

      ${
        report.anonymous
          ? '<span class="tag">Anonymous</span>'
          : report.reporterName
            ? `<span class="tag">${escapeHTML(report.reporterName)}</span>`
            : ""
      }

      <p class="hint">
        ${escapeHTML(report.createdAt || "")}
      </p>

      ${
        allowVoting
          ? `
            <div class="vote-area">
              <span class="vote-count">
                ▲ <span>${Number(report.voteCount) || 0}</span> votes
              </span>

              <button
                type="button"
                class="vote-button"
                data-report-id="${Number(report.id)}"
                data-voted="${report.hasVoted ? "true" : "false"}"
              >
                ${report.hasVoted ? "Remove vote" : "▲ Vote"}
              </button>
            </div>
          `
          : ""
      }
    </article>
  `).join("");

  if (!allowVoting) return;

  container.querySelectorAll(".vote-button").forEach(button => {
    button.addEventListener("click", async () => {
      const reportId = button.dataset.reportId;
      const hasVoted = button.dataset.voted === "true";

      button.disabled = true;

      try {
        const result = await api(
          `/api/reports/${reportId}/vote`,
          {
            method: hasVoted ? "DELETE" : "POST"
          }
        );

        const reportCard = button.closest(".report");

        const countElement =
          reportCard?.querySelector(".vote-count span");

        if (countElement) {
          countElement.textContent = result.voteCount ?? 0;
        }

        const newVotedState = !hasVoted;

        button.dataset.voted = String(newVotedState);

        button.textContent = newVotedState
          ? "Remove vote"
          : "▲ Upvote";

      } catch (error) {
        showMessage($("#pageMessage"), error.message, true);

      } finally {
        button.disabled = false;
      }
    });
  });
}


// ========================================
// DASHBOARD
// ========================================

 // ========================================
 // DASHBOARD
 // ========================================
async function loadDashboard() {
  try {
    const student = await api("/api/auth/me");
    console.log("Student API Response:", student);

    const reportsData = await api("/api/reports/my");

    const reports = Array.isArray(reportsData)
      ? reportsData
      : reportsData.reports || [];

    const welcomeName = document.getElementById("welcomeName");

    if (welcomeName) {
      welcomeName.textContent = student.firstName;
    }

    if (document.getElementById("totalCount")) {
      document.getElementById("totalCount").textContent = reports.length;
    }

    if (document.getElementById("pendingCount")) {
      document.getElementById("pendingCount").textContent =
        reports.filter(r =>
          String(r.status).toUpperCase() !== "RESOLVED"
        ).length;
    }

    if (document.getElementById("resolvedCount")) {
      document.getElementById("resolvedCount").textContent =
        reports.filter(r =>
          String(r.status).toUpperCase() === "RESOLVED"
        ).length;
    }

    renderReports(
      document.getElementById("recentReports"),
      reports.slice(0, 3)
    );

  } catch (error) {
    showMessage(
      document.getElementById("dashboardMessage"),
      error.message,
      true
    );
  }
}

// ========================================
// MY REPORTS
// ========================================

async function loadMyReports() {
  try {
    const data = await api("/api/reports/my");

    const reports = Array.isArray(data)
      ? data
      : data.reports || [];

    renderReports($("#myReports"), reports);

  } catch (error) {
    showMessage($("#pageMessage"), error.message, true);
  }
}


// ========================================
// COMMUNITY REPORTS
// ========================================

async function loadCommunity() {
  const container = $("#communityReports");

  if (!container) return;

  async function load(filter) {
    try {
      const data = await api(
        "/api/reports/community?filter=" +
        encodeURIComponent(filter)
      );

      const reports = Array.isArray(data)
        ? data
        : data.reports || [];

      renderReports(container, reports, true);

    } catch (error) {
      showMessage($("#pageMessage"), error.message, true);
    }
  }

  document.querySelectorAll("[data-filter]").forEach(button => {
    button.addEventListener("click", () => {
      document.querySelectorAll("[data-filter]").forEach(item => {
        item.classList.toggle("active", item === button);
      });

      load(button.dataset.filter);
    });
  });

  load("ALL");
}


// ========================================
// REPORT SUBMISSION
// ========================================

function setupReportForm() {
  const form = $("#reportForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    try {
      const body = Object.fromEntries(new FormData(form));

      body.anonymous = body.anonymous === "on";

      await api("/api/reports", {
        method: "POST",
        body: JSON.stringify(body)
      });

      showMessage(
        $("#formMessage"),
        "Your report has been submitted."
      );

      form.reset();

    } catch (error) {
      showMessage($("#formMessage"), error.message, true);
    }
  });
}


// ========================================
// PROFILE DETAILS
// ========================================

async function loadProfile() {
  const profileContainer = $("#profileDetails");

  if (!profileContainer) return;

  try {
    const student = await api("/api/auth/me");

    profileContainer.innerHTML = `
      <div class="profile-details">
        <div class="profile-item">
          <strong>First Name</strong>
          <span>${escapeHTML(student.firstName || "Not available")}</span>
        </div>

        <div class="profile-item">
          <strong>Last Name</strong>
          <span>${escapeHTML(student.lastName || "Not available")}</span>
        </div>

        <div class="profile-item">
          <strong>Email</strong>
          <span>${escapeHTML(student.email || "Not available")}</span>
        </div>

        <div class="profile-item">
          <strong>Student ID</strong>
          <span>${escapeHTML(String(student.studentId ?? student.id ?? "Not available"))}</span>
        </div>

        <div class="profile-item">
          <strong>Department</strong>
          <span>${escapeHTML(student.department || "Not available")}</span>
        </div>

        <div class="profile-item">
          <strong>Academic Year</strong>
          <span>${escapeHTML(String(student.year || "Not available"))}</span>
        </div>

        <div class="profile-item">
          <strong>Role</strong>
          <span>${escapeHTML(student.role || "STUDENT")}</span>
        </div>

        <div class="profile-item">
          <strong>Interests</strong>
          <span>${escapeHTML(
            Array.isArray(student.interests)
              ? student.interests.join(", ")
              : student.interests || "Not available"
          )}</span>
        </div>
      </div>
    `;

    try {
      const reportsData = await api("/api/reports/my");

      const reports = Array.isArray(reportsData)
        ? reportsData
        : reportsData.reports || [];

      const countElement = $("#profileReportCount");

      if (countElement) {
        countElement.textContent = reports.length;
      }

    } catch (error) {
      console.error("Could not load profile report count:", error);
    }

  } catch (error) {
    profileContainer.innerHTML = `
      <p class="error">${escapeHTML(error.message)}</p>
    `;
  }
}


// ========================================
// MOOD CALENDAR
// ========================================

function setupMoodCalendar() {
  const calendar = $("#moodCalendar");

  if (!calendar) return;

  const dateInput = $("#moodDate");
  const moodSelect = $("#selectedMood");
  const saveButton = $("#saveMood");
  const message = $("#moodMessage");

  if (!dateInput || !moodSelect || !saveButton) return;

  const savedMoods = {};

  const today = new Date();

  if (!dateInput.value) {
    dateInput.value =
      `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  }

  function drawCalendar() {
    const selectedDate = dateInput.value;

    if (!selectedDate) return;

    const date = new Date(selectedDate + "T12:00:00");

    if (Number.isNaN(date.getTime())) return;

    const year = date.getFullYear();
    const month = date.getMonth();

    const firstDay = new Date(year, month, 1).getDay();
    const totalDays = new Date(year, month + 1, 0).getDate();

    calendar.innerHTML = "";

    for (let i = 0; i < firstDay; i++) {
      calendar.insertAdjacentHTML(
        "beforeend",
        '<div class="day blank"></div>'
      );
    }

    for (let day = 1; day <= totalDays; day++) {
      const key =
        `${year}-${String(month + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

      const selectedClass =
        key === selectedDate ? " selected" : "";

      calendar.insertAdjacentHTML("beforeend", `
        <div class="day${selectedClass}">
          <small>${day}</small>
          <span>${escapeHTML(savedMoods[key] || "")}</span>
        </div>
      `);
    }
  }

  async function loadMoods() {
    try {
      const data = await api("/api/moods");

      Object.keys(savedMoods).forEach(key => {
        delete savedMoods[key];
      });

      if (Array.isArray(data)) {
        data.forEach(entry => {
          if (entry.date && entry.mood) {
            savedMoods[String(entry.date).substring(0, 10)] = entry.mood;
          }
        });
      }

      drawCalendar();

    } catch (error) {
      showMessage(message, error.message, true);
    }
  }

  document.querySelectorAll("[data-mood]").forEach(button => {
    button.addEventListener("click", () => {
      document.querySelectorAll("[data-mood]").forEach(item => {
        item.classList.toggle("active", item === button);
      });

      moodSelect.value = button.dataset.mood;
    });
  });

  saveButton.addEventListener("click", async () => {
    const date = dateInput.value;
    const mood = moodSelect.value;

    if (!date || !mood) {
      showMessage(message, "Please choose a mood first.", true);
      return;
    }

    saveButton.disabled = true;

    try {
      await api("/api/moods", {
        method: "POST",
        body: JSON.stringify({
          date: date,
          mood: mood
        })
      });

      savedMoods[date] = mood;

      drawCalendar();

      showMessage(message, "Mood saved successfully.");

    } catch (error) {
      showMessage(message, error.message, true);

    } finally {
      saveButton.disabled = false;
    }
  });

  dateInput.addEventListener("change", drawCalendar);

  drawCalendar();
  loadMoods();
}


// ========================================
// PAGE INITIALIZATION
// ========================================

document.addEventListener("DOMContentLoaded", () => {

  setupNavigation();

  setupLogin();

  setupRegistration();

  setupForgotPassword();

  setupVerifyResetOtp();

  setupResetPassword();

  if ($("#dashboardPage")) {
    loadDashboard();
  }

  if ($("#myReports")) {
    loadMyReports();
  }

  if ($("#communityReports")) {
    loadCommunity();
  }

  if ($("#reportForm")) {
    setupReportForm();
  }

  if ($("#profileDetails")) {
    loadProfile();
  }

  if ($("#moodCalendar")) {
    setupMoodCalendar();
  }

});

/* =====================================
   CAMPUSCONNECT PROFILE PAGE
   ===================================== */

async function loadProfilePage() {
    const profileDetails = document.getElementById("profileDetails");
    const pageMessage = document.getElementById("pageMessage");
    const reportCount = document.getElementById("profileReportCount");

    if (!profileDetails) return;

    const API = "https://campusconnect-backend-lxbi.onrender.com";

    function safeText(value) {
        return String(value ?? "Not provided").replace(/[&<>"']/g, char => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[char]);
    }

    try {
        const response = await fetch(`${API}/api/auth/me`, {
            method: "GET",
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error("Please login again to view your profile.");
        }

        const student = await response.json();

        profileDetails.innerHTML = `
            <div class="profile-row">
                <strong>Full Name</strong>
                <span>${safeText(student.firstName)} ${safeText(student.lastName)}</span>
            </div>

            <div class="profile-row">
                <strong>Email</strong>
                <span>${safeText(student.email)}</span>
            </div>

            <div class="profile-row">
                <strong>Department</strong>
                <span>${safeText(student.department)}</span>
            </div>

            <div class="profile-row">
                <strong>Year</strong>
                <span>${safeText(student.year)}</span>
            </div>

            <div class="profile-row">
                <strong>Role</strong>
                <span>${safeText(student.role)}</span>
            </div>
        `;

        if (pageMessage) {
            pageMessage.textContent = "";
        }

        // Load student's report count
        try {
            const reportsResponse = await fetch(`${API}/api/reports/my`, {
                method: "GET",
                credentials: "include"
            });

            if (reportsResponse.ok) {
                const reports = await reportsResponse.json();

                if (reportCount) {
                    reportCount.textContent =
                        Array.isArray(reports) ? reports.length : 0;
                }
            } else if (reportCount) {
                reportCount.textContent = "—";
            }
        } catch (reportError) {
            if (reportCount) reportCount.textContent = "—";
            console.error("Reports loading error:", reportError);
        }

    } catch (error) {
        profileDetails.innerHTML = `
            <p class="muted">${safeText(error.message)}</p>
        `;

        if (pageMessage) {
            pageMessage.textContent = error.message;
        }

        console.error("Profile loading error:", error);
    }
}

document.addEventListener("DOMContentLoaded", function () {
    if (document.getElementById("profileDetails")) {
        loadProfilePage();
    }
});

/* =====================================
   CAMPUSCONNECT MOOD CALENDAR
   ===================================== */

async function saveStudentMood() {
    const API = "https://campusconnect-backend-lxbi.onrender.com";

    const date = document.getElementById("moodDate")?.value;
    const mood = document.getElementById("selectedMood")?.value;
    const message = document.getElementById("moodMessage");

    if (!date || !mood) {
        if (message) message.textContent = "Please select date and mood.";
        return;
    }

    try {
        const response = await fetch(`${API}/api/moods`, {
            method: "POST",
            credentials: "include",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                date: date,
                mood: mood
            })
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Unable to save mood.");
        }

        if (message) message.textContent = "Mood saved successfully!";

        await loadStudentMoods();

    } catch (error) {
        if (message) message.textContent = error.message;
        console.error("Mood save error:", error);
    }
}


async function loadStudentMoods() {
    const API = "https://campusconnect-backend-lxbi.onrender.com";
    const calendar = document.getElementById("moodCalendar");

    if (!calendar) return;

    try {
        const response = await fetch(`${API}/api/moods`, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error("Unable to load mood history.");
        }

        const moods = await response.json();

        calendar.innerHTML = "";

        if (!Array.isArray(moods) || moods.length === 0) {
            calendar.textContent = "No mood entries yet.";
            return;
        }

        moods.forEach(entry => {
            const item = document.createElement("div");
            item.className = "profile-row";

            const date = document.createElement("strong");
            date.textContent = entry.date || entry.moodDate || "";

            const mood = document.createElement("span");
            mood.textContent = entry.mood || "";

            item.append(date, mood);
            calendar.appendChild(item);
        });

    } catch (error) {
        console.error("Mood loading error:", error);
        calendar.textContent = error.message;
    }
}


document.addEventListener("DOMContentLoaded", function () {

    const moodButtons = document.querySelectorAll("[data-mood]");
    const selectedMood = document.getElementById("selectedMood");
    const saveButton = document.getElementById("saveMood");

    moodButtons.forEach(button => {
        button.addEventListener("click", function () {
            if (selectedMood) {
                selectedMood.value = this.dataset.mood;
            }

            moodButtons.forEach(btn => {
                btn.classList.remove("active");
            });

            this.classList.add("active");
        });
    });

    if (saveButton) {
        saveButton.addEventListener("click", saveStudentMood);
    }

    if (document.getElementById("moodCalendar")) {
        loadStudentMoods();
    }

});
async function submitStudentReport(reportData) {
    const API = "https://campusconnect-backend-lxbi.onrender.com";

    const response = await fetch(`${API}/api/reports`, {
        method: "POST",
        credentials: "include",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(reportData)
    });

    const result = await response.json();

    if (!response.ok) {
        throw new Error(result.message || "Report submission failed");
    }

    return result;
}

/* =====================================
   CAMPUSCONNECT REPORT SUBMISSION
   ===================================== */

document.addEventListener("DOMContentLoaded", function () {

    const reportForm = document.getElementById("reportForm");

    if (!reportForm) return;

    reportForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        const message = document.getElementById("formMessage");
        const submitButton = reportForm.querySelector('button[type="submit"]');

        const formData = new FormData(reportForm);

        const reportData = {
            title: formData.get("title").trim(),
            category: formData.get("category"),
            description: formData.get("description").trim(),
            anonymous: formData.get("anonymous") === "on"
        };

        if (!reportData.title || !reportData.category || !reportData.description) {
            message.textContent = "Please fill all required fields.";
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = "Submitting...";

        try {

            const response = await fetch(
                "https://campusconnect-backend-lxbi.onrender.com/api/reports",
                {
                    method: "POST",
                    credentials: "include",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify(reportData)
                }
            );

            const result = await response.json();

            if (!response.ok) {
                throw new Error(
                    result.message || "Report submission failed. Please login again."
                );
            }

            message.textContent = "Report submitted successfully!";
            reportForm.reset();

        } catch (error) {

            message.textContent = error.message;
            console.error("Report submission error:", error);

        } finally {

            submitButton.disabled = false;
            submitButton.textContent = "Submit Report";

        }

    });

});
async function loadMyReports() {
    const container = document.getElementById("myReports");
    const message = document.getElementById("pageMessage");

    if (!container) return;

    try {
        const response = await fetch(
            "https://campusconnect-backend-lxbi.onrender.com/api/reports/my",
            { credentials: "include" }
        );

        const reports = await response.json();

        if (!response.ok) {
            throw new Error(reports.message || "Unable to load reports");
        }

        if (!Array.isArray(reports) || reports.length === 0) {
            container.innerHTML = '<div class="empty">No reports submitted yet.</div>';
            return;
        }

        container.innerHTML = reports.map(report => `
            <article class="report">
                <h3>${escapeHTML(report.title || "Untitled Report")}</h3>
                <p>${escapeHTML(report.description || "")}</p>
                <span class="tag">${escapeHTML(report.category || "")}</span>
                <span class="pill">${escapeHTML(report.status || "SUBMITTED")}</span>
            </article>
        `).join("");

    } catch (error) {
        if (message) message.textContent = error.message;
        container.innerHTML = '<div class="empty">Could not load reports. Please try again.</div>';
        console.error("My reports error:", error);
    }
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", loadMyReports);
} else {
    loadMyReports();
}
function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}
async function loadCommunityReports(filter = "ALL") {
    const container = document.getElementById("communityReports");
    const message = document.getElementById("pageMessage");

    if (!container) return;

    try {
        const response = await fetch(
            "https://campusconnect-backend-lxbi.onrender.com/api/reports",
            { credentials: "include" }
        );

        const reports = await response.json();

        if (!response.ok) {
            throw new Error(reports.message || "Unable to load reports");
        }

        const filteredReports = reports.filter(report => {
            if (filter === "ANONYMOUS") return report.anonymous === true;
            if (filter === "IDENTIFIED") return report.anonymous === false;
            return true;
        });

        if (filteredReports.length === 0) {
            container.innerHTML =
                '<div class="empty">No community reports found.</div>';
            return;
        }

        container.innerHTML = filteredReports.map(report => `
            <article class="report">
                <h3>${escapeHTML(report.title || "Untitled Report")}</h3>

                <p>${escapeHTML(report.description || "")}</p>

                <div class="tags">
                    <span class="tag">${escapeHTML(report.category || "")}</span>
                    <span class="pill">${escapeHTML(report.status || "SUBMITTED")}</span>
                </div>

                <p class="muted">
                    ${report.anonymous
                        ? "Posted anonymously"
                        : "Posted by " + escapeHTML(report.studentName || "Student")}
                </p>

                <div class="vote-section">
                    <span>Votes: ${Number(report.voteCount || 0)}</span>

                    <button
                        type="button"
                        class="vote-button"
                        data-id="${report.id}"
                        data-voted="${report.hasVoted === true}">
                        ${report.hasVoted === true ? "Remove Vote" : "Vote"}
                    </button>
                </div>
            </article>
        `).join("");

        if (message) message.textContent = "";

    } catch (error) {
        container.innerHTML =
            '<div class="empty">Unable to load community reports.</div>';
        if (message) message.textContent = error.message;
        console.error("Community reports error:", error);
    }
}


// Filter buttons
document.querySelectorAll(".tabs button[data-filter]").forEach(button => {
    button.addEventListener("click", () => {
        document.querySelectorAll(".tabs button").forEach(btn =>
            btn.classList.remove("active")
        );

        button.classList.add("active");
        loadCommunityReports(button.dataset.filter);
    });
});


// Vote and Remove Vote buttons
document.addEventListener("click", async event => {
    const button = event.target.closest(".vote-button");

    if (!button) return;

    const reportId = button.dataset.id;
    const alreadyVoted = button.dataset.voted === "true";

    button.disabled = true;

    try {
        const response = await fetch(
            `https://campusconnect-backend-lxbi.onrender.com/api/reports/${reportId}/vote`,
            {
                method: alreadyVoted ? "DELETE" : "POST",
                credentials: "include"
            }
        );

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Vote action failed");
        }

        const activeFilter =
            document.querySelector(".tabs button.active")?.dataset.filter || "ALL";

        await loadCommunityReports(activeFilter);

    } catch (error) {
        alert(error.message);
        button.disabled = false;
    }
});


// Load community reports when page opens
if (document.getElementById("communityReports")) {
    loadCommunityReports();
}