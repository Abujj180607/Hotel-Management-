export function escapeHtml(value) {
	if (value === null || value === undefined) return "";
	return String(value)
		.replace(/&/g, "&amp;")
		.replace(/</g, "&lt;")
		.replace(/>/g, "&gt;")
		.replace(/"/g, "&quot;")
		.replace(/'/g, "&#39;");
}

export function formatCurrency(amount) {
	const num = Number(amount ?? 0);
	if (Number.isNaN(num)) return "$0.00";
	return new Intl.NumberFormat("en-US", {
		style: "currency",
		currency: "USD",
		minimumFractionDigits: 2,
	}).format(num);
}

export function formatDate(dateStr) {
	if (!dateStr) return "—";
	const date = new Date(dateStr.includes("T") ? dateStr : `${dateStr}T00:00:00`);
	if (Number.isNaN(date.getTime())) return escapeHtml(dateStr);
	return date.toLocaleDateString("en-US", {
		year: "numeric",
		month: "short",
		day: "numeric",
	});
}

export function statusBadge(status) {
	const normalized = String(status || "").toUpperCase();
	let tone = "badge-neutral";
	if (["AVAILABLE", "CONFIRMED", "COMPLETED", "ACTIVE"].includes(normalized)) {
		tone = "badge-success";
	} else if (["RESERVED", "PENDING"].includes(normalized)) {
		tone = "badge-warning";
	} else if (["CHECKED_IN", "OCCUPIED", "CHECKED_OUT"].includes(normalized)) {
		tone = "badge-info";
	} else if (["CANCELLED", "FAILED", "MAINTENANCE", "REFUNDED", "INACTIVE"].includes(normalized)) {
		tone = "badge-danger";
	}
	return `<span class="badge ${tone}">${escapeHtml(normalized || "UNKNOWN")}</span>`;
}

export function renderLoading(container, message = "Loading live data...") {
	container.innerHTML = `
		<div class="card">
			<div class="state-box">
				<div class="spinner" aria-hidden="true"></div>
				<p class="state-title">${escapeHtml(message)}</p>
				<p class="state-desc">Fetching records from RV College Of Hotel Management backend.</p>
			</div>
		</div>
	`;
}

export function renderError(container, message, onRetry) {
	container.innerHTML = `
		<div class="card">
			<div class="state-box">
				<p class="state-title">Unable to load data</p>
				<p class="state-desc">${escapeHtml(message || "An unexpected error occurred.")}</p>
				<button class="btn btn-primary btn-sm" id="retryViewBtn" type="button">Retry</button>
			</div>
		</div>
	`;
	const btn = container.querySelector("#retryViewBtn");
	if (btn && onRetry) {
		btn.addEventListener("click", onRetry);
	}
}

export function renderEmpty(title, description, actionHtml = "") {
	return `
		<div class="state-box">
			<p class="state-title">${escapeHtml(title)}</p>
			<p class="state-desc">${escapeHtml(description)}</p>
			${actionHtml}
		</div>
	`;
}

export function showToast(message, type = "info") {
	const container = document.getElementById("toastContainer");
	if (!container) return;
	const toast = document.createElement("div");
	toast.className = `toast ${type}`;
	toast.textContent = message;
	container.appendChild(toast);
	setTimeout(() => {
		toast.remove();
	}, 4000);
}

export function openModal(title, bodyHtml) {
	const backdrop = document.getElementById("modalBackdrop");
	const titleEl = document.getElementById("modalTitle");
	const bodyEl = document.getElementById("modalBody");
	titleEl.textContent = title;
	bodyEl.innerHTML = bodyHtml;
	backdrop.classList.remove("hidden");
	return bodyEl;
}

export function closeModal() {
	const backdrop = document.getElementById("modalBackdrop");
	const bodyEl = document.getElementById("modalBody");
	backdrop.classList.add("hidden");
	bodyEl.innerHTML = "";
}

export function clearFieldErrors(form) {
	form.querySelectorAll(".field-error").forEach((el) => {
		el.textContent = "";
	});
}

export function applyFieldErrors(form, fieldErrors) {
	if (!fieldErrors) return;
	Object.entries(fieldErrors).forEach(([field, msg]) => {
		const target = form.querySelector(`[data-error-for="${field}"]`);
		if (target) {
			target.textContent = msg;
		}
	});
}
