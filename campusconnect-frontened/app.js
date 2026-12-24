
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
  const response = await fetch(API + path, {
    ...options,
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {})
    }
  });

  const responseText = await response.text();

  let data = {};

  try {
    data = responseText ? JSON.parse(responseText) : {};
  } catch {
    data = { message: responseText };
  }

  if (!response.ok) {
    throw new Error(
      data.message ||
      data.error ||
      `Request failed: ${response.status}`
    );
  }

  return data;
}


// ========================================
// HTML ESCAPING
// ========================================

function escapeHTML(value) {
  return String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;"
  })[character]);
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

function setupRegistration() {
  const form = $("#registerForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    try {
      const body = Object.fromEntries(new FormData(form));

      await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify(body)
      });

      showMessage(
        $("#formMessage"),
        "Registration successful! Redirecting to login..."
      );

      setTimeout(() => {
        location.href = "login.html";
      }, 1000);

    } catch (error) {
      showMessage($("#formMessage"), error.message, true);
    }
  });
}


// ========================================
// FORGOT PASSWORD - SEND OTP
// ========================================

function setupForgotPassword() {
  const form = $("#forgotPasswordForm");

  if (!form) return;

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const button = form.querySelector('button[type="submit"]');

    if (button) button.disabled = true;

    try {
      const body = Object.fromEntries(new FormData(form));

      const result = await api("/api/auth/forgot-password", {
        method: "POST",
        body: JSON.stringify(body)
      });

      showMessage(
        $("#forgotMessage"),
        result.message || "OTP sent successfully!"
      );

    } catch (error) {
      showMessage(
        $("#forgotMessage"),
        error.message,
        true
      );

    } finally {
      if (button) button.disabled = false;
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

async function loadDashboard() {
  try {
    const [student, reportsData] = await Promise.all([
      api("/api/auth/me"),
      api("/api/reports/my")
    ]);

    const reports = Array.isArray(reportsData)
      ? reportsData
      : reportsData.reports || [];

    if ($("#welcomeName")) {
      $("#welcomeName").textContent =
        student.firstName || "Student";
    }

    if ($("#totalCount")) {
      $("#totalCount").textContent = reports.length;
    }

    if ($("#pendingCount")) {
      $("#pendingCount").textContent = reports.filter(
        report =>
          String(report.status).toUpperCase() !== "RESOLVED"
      ).length;
    }

    if ($("#resolvedCount")) {
      $("#resolvedCount").textContent = reports.filter(
        report =>
          String(report.status).toUpperCase() === "RESOLVED"
      ).length;
    }

    renderReports($("#recentReports"), reports.slice(0, 3));

  } catch (error) {
    showMessage($("#dashboardMessage"), error.message, true);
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
