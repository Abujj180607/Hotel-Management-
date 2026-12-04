import { api, ApiError } from "../api.js";
import { setApiStatus } from "../main.js";
import {
	applyFieldErrors,
	clearFieldErrors,
	closeModal,
	escapeHtml,
	formatCurrency,
	formatDate,
	openModal,
	renderEmpty,
	renderError,
	renderLoading,
	showToast,
	statusBadge,
} from "../utils.js";

const EMPLOYEE_ROLES = ["MANAGER", "RECEPTIONIST", "HOUSEKEEPING", "CHEF", "MAINTENANCE", "SECURITY"];

export async function renderEmployees(container, roleFilter = "") {
	renderLoading(container, "Loading staff directory...");

	try {
		const employees = await api.employees.getAll(roleFilter || null);
		setApiStatus(true);
		drawEmployeesView(container, employees, roleFilter);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderEmployees(container, roleFilter));
	}
}

function drawEmployeesView(container, employees, roleFilter) {
	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<select class="select" id="employeeRoleFilter" aria-label="Filter by role">
					<option value="">All Roles</option>
					${EMPLOYEE_ROLES.map((r) => `<option value="${r}" ${roleFilter === r ? "selected" : ""}>${r}</option>`).join("")}
				</select>
			</div>
			<button class="btn btn-primary btn-sm" id="addEmployeeBtn" type="button">+ Add Employee</button>
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">Staff Roster (${employees.length})</h2>
			</div>
			${
				employees.length === 0
					? renderEmpty("No employees found", "Add a staff member or clear the role filter.")
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Code</th>
								<th>Name</th>
								<th>Role</th>
								<th>Email</th>
								<th>Salary</th>
								<th>Hire Date</th>
								<th>Status</th>
								<th>Actions</th>
							</tr>
						</thead>
						<tbody>
							${employees
								.map(
									(emp) => `
								<tr>
									<td class="mono">${escapeHtml(emp.employeeCode)}</td>
									<td><strong>${escapeHtml(emp.fullName)}</strong></td>
									<td>${escapeHtml(emp.role)}</td>
									<td>${escapeHtml(emp.email)}</td>
									<td class="num">${formatCurrency(emp.salary)}</td>
									<td class="num">${formatDate(emp.hireDate)}</td>
									<td>${statusBadge(emp.active ? "ACTIVE" : "INACTIVE")}</td>
									<td>
										<div class="actions-cell">
											<button class="btn btn-secondary btn-sm" data-edit-emp="${emp.id}" type="button">Edit</button>
											<button class="btn btn-danger btn-sm" data-delete-emp="${emp.id}" type="button">Delete</button>
										</div>
									</td>
								</tr>
							`
								)
								.join("")}
						</tbody>
					</table>
				</div>
			`
			}
		</div>
	`;

	container.querySelector("#employeeRoleFilter")?.addEventListener("change", (e) => {
		renderEmployees(container, e.target.value);
	});

	container.querySelector("#addEmployeeBtn")?.addEventListener("click", () =>
		openEmployeeModal(container, null)
	);

	container.querySelectorAll("[data-edit-emp]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const emp = employees.find((e) => String(e.id) === btn.dataset.editEmp);
			if (emp) openEmployeeModal(container, emp);
		});
	});

	container.querySelectorAll("[data-delete-emp]").forEach((btn) => {
		btn.addEventListener("click", async () => {
			if (!confirm("Delete this employee record?")) return;
			try {
				await api.employees.remove(btn.dataset.deleteEmp);
				showToast("Employee deleted.", "success");
				renderEmployees(container, roleFilter);
			} catch (err) {
				showToast(err.message, "error");
			}
		});
	});
}

function openEmployeeModal(container, emp) {
	const isEdit = Boolean(emp);
	const body = openModal(
		isEdit ? `Edit ${emp.fullName}` : "Add New Employee",
		`
		<form id="employeeForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="empFirstName">First Name</label>
					<input class="input" id="empFirstName" name="firstName" required value="${escapeHtml(emp?.firstName || "")}" />
					<span class="field-error" data-error-for="firstName"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="empLastName">Last Name</label>
					<input class="input" id="empLastName" name="lastName" required value="${escapeHtml(emp?.lastName || "")}" />
					<span class="field-error" data-error-for="lastName"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="empEmail">Email</label>
					<input class="input" id="empEmail" name="email" type="email" required value="${escapeHtml(emp?.email || "")}" />
					<span class="field-error" data-error-for="email"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="empPhone">Phone</label>
					<input class="input" id="empPhone" name="phone" required value="${escapeHtml(emp?.phone || "")}" />
					<span class="field-error" data-error-for="phone"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="employeeCode">Employee Code</label>
					<input class="input" id="employeeCode" name="employeeCode" required value="${escapeHtml(emp?.employeeCode || "")}" />
					<span class="field-error" data-error-for="employeeCode"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="empRole">Role</label>
					<select class="select" id="empRole" name="role" required>
						${EMPLOYEE_ROLES.map((r) => `<option value="${r}" ${emp?.role === r ? "selected" : ""}>${r}</option>`).join("")}
					</select>
				</div>
				<div class="form-field">
					<label class="form-label" for="salary">Salary ($)</label>
					<input class="input" id="salary" name="salary" type="number" step="0.01" min="0" required value="${emp?.salary ?? ""}" />
					<span class="field-error" data-error-for="salary"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="hireDate">Hire Date</label>
					<input class="input" id="hireDate" name="hireDate" type="date" required value="${emp?.hireDate || ""}" />
					<span class="field-error" data-error-for="hireDate"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="empActive">Employment Status</label>
					<select class="select" id="empActive" name="active">
						<option value="true" ${emp?.active !== false ? "selected" : ""}>Active</option>
						<option value="false" ${emp?.active === false ? "selected" : ""}>Inactive</option>
					</select>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelEmpModal">Cancel</button>
				<button class="btn btn-primary" type="submit">${isEdit ? "Save Changes" : "Create Employee"}</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelEmpModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#employeeForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			firstName: form.firstName.value.trim(),
			lastName: form.lastName.value.trim(),
			email: form.email.value.trim(),
			phone: form.phone.value.trim(),
			employeeCode: form.employeeCode.value.trim(),
			role: form.role.value,
			salary: Number(form.salary.value),
			hireDate: form.hireDate.value,
			active: form.active.value === "true",
		};

		try {
			if (isEdit) {
				await api.employees.update(emp.id, payload);
				showToast("Employee updated.", "success");
			} else {
				await api.employees.create(payload);
				showToast("Employee created.", "success");
			}
			closeModal();
			renderEmployees(container);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}
