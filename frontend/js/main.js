import { api } from "./api.js";
import { state, VIEW_META } from "./state.js";
import { closeModal, showToast } from "./utils.js";
import { renderDashboard } from "./views/dashboard.js";
import { renderRooms } from "./views/rooms.js";
import { renderBookings } from "./views/bookings.js";
import { renderCustomers } from "./views/customers.js";
import { renderPayments } from "./views/payments.js";
import { renderEmployees } from "./views/employees.js";
import { renderUsers } from "./views/users.js";

const VIEW_HANDLERS = {
	dashboard: renderDashboard,
	rooms: renderRooms,
	bookings: renderBookings,
	customers: renderCustomers,
	payments: renderPayments,
	employees: renderEmployees,
	users: renderUsers,
};

export function setApiStatus(online) {
	state.apiOnline = online;
	const pill = document.getElementById("apiStatusPill");
	const text = pill?.querySelector(".api-status-text");
	if (!pill || !text) return;
	pill.classList.remove("online", "offline");
	pill.classList.add(online ? "online" : "offline");
	text.textContent = online ? "API: Connected" : "API: Disconnected";
}

export function navigateTo(view) {
	if (!VIEW_HANDLERS[view]) return;
	state.currentView = view;

	document.querySelectorAll(".nav-item").forEach((btn) => {
		btn.classList.toggle("active", btn.dataset.view === view);
	});

	const meta = VIEW_META[view];
	document.getElementById("pageTitle").textContent = meta.title;
	document.getElementById("pageSubtitle").textContent = meta.subtitle;

	closeSidebar();
	const mainContent = document.getElementById("mainContent");
	VIEW_HANDLERS[view](mainContent);
}

function openSidebar() {
	document.getElementById("sidebar")?.classList.add("open");
	document.getElementById("sidebarBackdrop")?.classList.add("visible");
}

function closeSidebar() {
	document.getElementById("sidebar")?.classList.remove("open");
	document.getElementById("sidebarBackdrop")?.classList.remove("visible");
}

function showLoginScreen() {
	state.user = null;
	document.getElementById("appShell")?.classList.add("hidden");
	document.getElementById("registerView")?.classList.add("hidden");
	document.getElementById("loginView")?.classList.remove("hidden");
	document.getElementById("currentUserBadge")?.classList.add("hidden");
	document.getElementById("logoutBtn")?.classList.add("hidden");
}

function showRegisterScreen() {
	document.getElementById("loginView")?.classList.add("hidden");
	document.getElementById("registerError")?.classList.add("hidden");
	document.getElementById("registerSuccess")?.classList.add("hidden");
	document.getElementById("registerView")?.classList.remove("hidden");
}

const ROLE_VIEWS = {
	ADMIN: ["dashboard", "rooms", "bookings", "customers", "payments", "employees", "users"],
	STAFF: ["dashboard", "rooms", "bookings", "customers", "payments"],
	CUSTOMER: ["rooms", "bookings", "payments"],
};

function applyRoleNavigation(role) {
	const allowed = ROLE_VIEWS[role] || [];
	document.querySelectorAll(".nav-item").forEach((btn) => {
		const isAllowed = allowed.includes(btn.dataset.view);
		btn.classList.toggle("hidden", !isAllowed);
	});
}

function showDashboardShell(user) {
	state.user = user;
	document.getElementById("loginView")?.classList.add("hidden");
	document.getElementById("appShell")?.classList.remove("hidden");

	const badge = document.getElementById("currentUserBadge");
	if (badge) {
		badge.textContent = `${user.username} (${user.role})`;
		badge.classList.remove("hidden");
	}
	document.getElementById("logoutBtn")?.classList.remove("hidden");
	applyRoleNavigation(user.role);
	const defaultView = user.role === "CUSTOMER" ? "rooms" : "dashboard";
	navigateTo(defaultView);
}

async function checkSessionAndBoot() {
	try {
		const user = await api.auth.me();
		showDashboardShell(user);
	} catch {
		showLoginScreen();
	}
}

function initLoginForm() {
	const form = document.getElementById("loginForm");
	const errorBox = document.getElementById("loginError");
	const submitBtn = document.getElementById("loginSubmitBtn");
	const passwordInput = document.getElementById("loginPassword");
	const toggleBtn = document.getElementById("togglePasswordBtn");

	toggleBtn?.addEventListener("click", () => {
		if (!passwordInput) return;
		const isPassword = passwordInput.type === "password";
		passwordInput.type = isPassword ? "text" : "password";
		toggleBtn.textContent = isPassword ? "Hide" : "Show";
	});

	form?.addEventListener("submit", async (event) => {
		event.preventDefault();
		errorBox?.classList.add("hidden");

		const username = form.username.value.trim();
		const password = form.password.value;
		if (!username || !password) {
			if (errorBox) {
				errorBox.textContent = "Please enter both username and password.";
				errorBox.classList.remove("hidden");
			}
			return;
		}

		submitBtn.disabled = true;
		submitBtn.textContent = "Signing in...";

		try {
			const user = await api.auth.login(username, password);
			form.reset();
			showDashboardShell(user);
		} catch (err) {
			if (errorBox) {
				errorBox.textContent = err.message || "Invalid username or password.";
				errorBox.classList.remove("hidden");
			}
		} finally {
			submitBtn.disabled = false;
			submitBtn.textContent = "Sign In";
		}
	});
}

function initShell() {
	const dateEl = document.getElementById("topbarDate");
	if (dateEl) {
		dateEl.textContent = new Date().toLocaleDateString("en-US", {
			weekday: "short",
			month: "short",
			day: "numeric",
			year: "numeric",
		});
	}

	document.getElementById("sidebarNav")?.addEventListener("click", (event) => {
		const btn = event.target.closest(".nav-item");
		if (btn?.dataset.view) {
			navigateTo(btn.dataset.view);
		}
	});

	document.getElementById("mobileMenuBtn")?.addEventListener("click", openSidebar);
	document.getElementById("sidebarCloseBtn")?.addEventListener("click", closeSidebar);
	document.getElementById("sidebarBackdrop")?.addEventListener("click", closeSidebar);

	document.getElementById("globalRefreshBtn")?.addEventListener("click", () => {
		navigateTo(state.currentView);
	});

	document.getElementById("logoutBtn")?.addEventListener("click", async () => {
		try {
			await api.auth.logout();
			showToast("Signed out.", "success");
		} catch (err) {
			showToast(err.message || "Signed out.", "info");
		} finally {
			showLoginScreen();
		}
	});

	document.getElementById("modalCloseBtn")?.addEventListener("click", closeModal);
	document.getElementById("modalBackdrop")?.addEventListener("click", (event) => {
		if (event.target.id === "modalBackdrop") {
			closeModal();
		}
	});

	initLoginForm();
	initRegisterForm();
	checkSessionAndBoot();
}

function initRegisterForm() {
	const showRegBtn = document.getElementById("showRegisterBtn");
	const showLoginBtn = document.getElementById("showLoginBtn");
	const form = document.getElementById("registerForm");
	const errorBox = document.getElementById("registerError");
	const successBox = document.getElementById("registerSuccess");
	const submitBtn = document.getElementById("registerSubmitBtn");
	const regPassword = document.getElementById("regPassword");
	const toggleRegBtn = document.getElementById("toggleRegPasswordBtn");

	showRegBtn?.addEventListener("click", showRegisterScreen);
	showLoginBtn?.addEventListener("click", showLoginScreen);

	toggleRegBtn?.addEventListener("click", () => {
		if (!regPassword) return;
		const isPassword = regPassword.type === "password";
		regPassword.type = isPassword ? "text" : "password";
		toggleRegBtn.textContent = isPassword ? "Hide" : "Show";
	});

	form?.addEventListener("submit", async (event) => {
		event.preventDefault();
		errorBox?.classList.add("hidden");
		successBox?.classList.add("hidden");

		const password = form.password.value;
		const confirmPassword = form.confirmPassword.value;
		if (password !== confirmPassword) {
			if (errorBox) {
				errorBox.textContent = "Passwords do not match.";
				errorBox.classList.remove("hidden");
			}
			return;
		}

		const payload = {
			firstName: form.firstName.value.trim(),
			lastName: form.lastName.value.trim(),
			username: form.username.value.trim(),
			email: form.email.value.trim(),
			phone: form.phone.value.trim(),
			address: form.address.value.trim() || null,
			password,
		};

		submitBtn.disabled = true;
		submitBtn.textContent = "Creating account...";

		try {
			await api.auth.register(payload);
			form.reset();
			if (successBox) {
				successBox.textContent = "Account created successfully. You can now sign in.";
				successBox.classList.remove("hidden");
			}
		} catch (err) {
			const fieldMsg = err.fieldErrors ? Object.values(err.fieldErrors)[0] : null;
			if (errorBox) {
				errorBox.textContent = fieldMsg || err.message || "Registration failed.";
				errorBox.classList.remove("hidden");
			}
		} finally {
			submitBtn.disabled = false;
			submitBtn.textContent = "Create Account";
		}
	});
}

document.addEventListener("DOMContentLoaded", initShell);
