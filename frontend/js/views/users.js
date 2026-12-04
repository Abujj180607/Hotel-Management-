import { api, ApiError } from "../api.js";
import { setApiStatus } from "../main.js";
import { state } from "../state.js";
import {
	applyFieldErrors,
	clearFieldErrors,
	closeModal,
	escapeHtml,
	formatDate,
	openModal,
	renderEmpty,
	renderError,
	renderLoading,
	showToast,
	statusBadge,
} from "../utils.js";

const USER_ROLES = ["ADMIN", "STAFF", "CUSTOMER"];

export async function renderUsers(container) {
	renderLoading(container, "Loading user accounts...");

	try {
		const [users, employees, customers] = await Promise.all([
			api.users.getAll(),
			api.employees.getAll(),
			api.customers.getAll(),
		]);
		setApiStatus(true);
		drawUsersView(container, users, employees, customers);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderUsers(container));
	}
}

function drawUsersView(container, users, employees, customers, filters = {}) {
	const search = (filters.search || "").trim().toLowerCase();
	const roleFilter = filters.role || "";
	const statusFilter = filters.status || "";

	const empByUserId = new Map(employees.filter((e) => e.userId).map((e) => [e.userId, e]));
	const custByUserId = new Map(customers.filter((c) => c.userId).map((c) => [c.userId, c]));

	const filtered = users.filter((u) => {
		if (search && !u.username.toLowerCase().includes(search)) return false;
		if (roleFilter && u.role !== roleFilter) return false;
		if (statusFilter === "ENABLED" && !u.enabled) return false;
		if (statusFilter === "DISABLED" && u.enabled) return false;
		return true;
	});

	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<input class="input" type="search" id="userSearchInput" placeholder="Search username..." value="${escapeHtml(filters.search || "")}" />
				<select class="select" id="userRoleFilter" aria-label="Filter by role">
					<option value="">All Roles</option>
					${USER_ROLES.map((r) => `<option value="${r}" ${roleFilter === r ? "selected" : ""}>${r}</option>`).join("")}
				</select>
				<select class="select" id="userStatusFilter" aria-label="Filter by status">
					<option value="">All Statuses</option>
					<option value="ENABLED" ${statusFilter === "ENABLED" ? "selected" : ""}>Enabled</option>
					<option value="DISABLED" ${statusFilter === "DISABLED" ? "selected" : ""}>Disabled</option>
				</select>
			</div>
			<button class="btn btn-primary btn-sm" id="addUserBtn" type="button">+ Create User</button>
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">User Accounts (${filtered.length})</h2>
			</div>
			${
				filtered.length === 0
					? renderEmpty("No users found", "Create a new user account or adjust your filters.")
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Username</th>
								<th>Role</th>
								<th>Status</th>
								<th>Linked Profile</th>
								<th>Created</th>
								<th>Actions</th>
							</tr>
						</thead>
						<tbody>
							${filtered
								.map((u) => {
									const emp = empByUserId.get(u.id);
									const cust = custByUserId.get(u.id);
									const linked = emp
										? `Employee: ${escapeHtml(emp.fullName)}`
										: cust
										? `Customer: ${escapeHtml(cust.fullName)}`
										: "—";
									return `
								<tr>
									<td class="mono"><strong>${escapeHtml(u.username)}</strong></td>
									<td>${statusBadge(u.role)}</td>
									<td>${statusBadge(u.enabled ? "ACTIVE" : "INACTIVE")}</td>
									<td>${linked}</td>
									<td class="num">${formatDate(u.createdAt)}</td>
									<td>
										<div class="actions-cell">
											<button class="btn btn-secondary btn-sm" data-edit-user="${u.id}" type="button">Manage</button>
										</div>
									</td>
								</tr>
							`;
								})
								.join("")}
						</tbody>
					</table>
				</div>
			`
			}
		</div>
	`;

	const reapply = () =>
		drawUsersView(container, users, employees, customers, {
			search: container.querySelector("#userSearchInput").value,
			role: container.querySelector("#userRoleFilter").value,
			status: container.querySelector("#userStatusFilter").value,
		});

	container.querySelector("#userSearchInput")?.addEventListener("input", reapply);
	container.querySelector("#userRoleFilter")?.addEventListener("change", reapply);
	container.querySelector("#userStatusFilter")?.addEventListener("change", reapply);

	container.querySelector("#addUserBtn")?.addEventListener("click", () =>
		openUserModal(container, null, employees, customers)
	);

	container.querySelectorAll("[data-edit-user]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const user = users.find((u) => String(u.id) === btn.dataset.editUser);
			if (user) openUserModal(container, user, employees, customers);
		});
	});
}

function openUserModal(container, user, employees, customers) {
	const isEdit = Boolean(user);
	const isSelf = isEdit && state.user?.username === user.username;
	const unlinkedEmployees = employees.filter((e) => !e.userId);
	const unlinkedCustomers = customers.filter((c) => !c.userId);

	const body = openModal(
		isEdit ? `Manage User: ${user.username}` : "Create User Account",
		`
		<form id="userForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="uUsername">Username</label>
					<input class="input" id="uUsername" name="username" required value="${escapeHtml(user?.username || "")}" />
					<span class="field-error" data-error-for="username"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="uRole">Role</label>
					<select class="select" id="uRole" name="role" required>
						${USER_ROLES.map((r) => `<option value="${r}" ${user?.role === r ? "selected" : ""}>${r}</option>`).join("")}
					</select>
					<span class="field-error" data-error-for="role"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="uPassword">${isEdit ? "New Password (Optional)" : "Password"}</label>
					<input class="input" id="uPassword" name="password" type="password" ${isEdit ? "" : "required"} />
					<span class="field-error" data-error-for="password"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="uConfirmPassword">Confirm Password</label>
					<input class="input" id="uConfirmPassword" name="confirmPassword" type="password" ${isEdit ? "" : "required"} />
				</div>
				<div class="form-field full">
					<label class="form-label" for="uEnabled">Account Status</label>
					<select class="select" id="uEnabled" name="enabled" ${isSelf ? "disabled" : ""}>
						<option value="true" ${user?.enabled !== false ? "selected" : ""}>Enabled</option>
						<option value="false" ${user?.enabled === false ? "selected" : ""}>Disabled</option>
					</select>
					${isSelf ? `<span class="field-error" style="color: var(--text-secondary);">You cannot disable your own active administrator account.</span>` : ""}
				</div>
				${
					!isEdit
						? `
				<div class="form-field full">
					<label class="form-label" for="uLinkProfile">Link to Existing Profile (Optional)</label>
					<select class="select" id="uLinkProfile" name="linkProfile">
						<option value="">None</option>
						${unlinkedEmployees.map((e) => `<option value="EMP:${e.id}">Employee: ${escapeHtml(e.fullName)} (${escapeHtml(e.employeeCode)})</option>`).join("")}
						${unlinkedCustomers.map((c) => `<option value="CUST:${c.id}">Customer: ${escapeHtml(c.fullName)} (${escapeHtml(c.email)})</option>`).join("")}
					</select>
				</div>
				`
						: ""
				}
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelUserModal">Cancel</button>
				<button class="btn btn-primary" type="submit">${isEdit ? "Save Changes" : "Create User"}</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelUserModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#userForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);

		const password = form.password.value;
		const confirmPassword = form.confirmPassword.value;
		if ((password || !isEdit) && password !== confirmPassword) {
			showToast("Passwords do not match.", "error");
			return;
		}

		const payload = {
			username: form.username.value.trim(),
			password: password || null,
			role: form.role.value,
			enabled: isSelf ? true : form.enabled.value === "true",
		};

		try {
			if (isEdit) {
				await api.users.update(user.id, payload);
				showToast("User updated.", "success");
			} else {
				const created = await api.users.create(payload);
				const linkVal = form.linkProfile?.value || "";
				if (linkVal.startsWith("EMP:")) {
					const empId = Number(linkVal.slice(4));
					const emp = employees.find((x) => x.id === empId);
					if (emp) {
						await api.employees.update(emp.id, {
							firstName: emp.firstName,
							lastName: emp.lastName,
							email: emp.email,
							phone: emp.phone,
							employeeCode: emp.employeeCode,
							role: emp.role,
							salary: emp.salary,
							hireDate: emp.hireDate,
							active: emp.active,
							userId: created.id,
						});
					}
				} else if (linkVal.startsWith("CUST:")) {
					const custId = Number(linkVal.slice(5));
					const cust = customers.find((x) => x.id === custId);
					if (cust) {
						await api.customers.update(cust.id, {
							firstName: cust.firstName,
							lastName: cust.lastName,
							email: cust.email,
							phone: cust.phone,
							idProofNumber: cust.idProofNumber,
							address: cust.address,
							userId: created.id,
						});
					}
				}
				showToast("User account created.", "success");
			}
			closeModal();
			renderUsers(container);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}
