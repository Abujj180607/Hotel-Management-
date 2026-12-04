import { api, ApiError } from "../api.js";
import { setApiStatus } from "../main.js";
import {
	applyFieldErrors,
	clearFieldErrors,
	closeModal,
	escapeHtml,
	openModal,
	renderEmpty,
	renderError,
	renderLoading,
	showToast,
} from "../utils.js";

export async function renderCustomers(container) {
	renderLoading(container, "Loading customer directory...");

	try {
		const customers = await api.customers.getAll();
		setApiStatus(true);
		drawCustomersView(container, customers);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderCustomers(container));
	}
}

function drawCustomersView(container, customers, searchTerm = "") {
	const filtered = searchTerm
		? customers.filter((c) =>
				`${c.fullName} ${c.email} ${c.phone} ${c.idProofNumber}`
					.toLowerCase()
					.includes(searchTerm.toLowerCase())
		  )
		: customers;

	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<input class="input" type="search" id="customerSearchInput" placeholder="Search name, email, phone, ID..." value="${escapeHtml(searchTerm)}" />
			</div>
			<button class="btn btn-primary btn-sm" id="addCustomerBtn" type="button">+ Add Customer</button>
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">Guest Directory (${filtered.length})</h2>
			</div>
			${
				filtered.length === 0
					? renderEmpty("No customers found", "Add a guest profile or adjust your search query.")
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Name</th>
								<th>Email</th>
								<th>Phone</th>
								<th>ID Proof</th>
								<th>Address</th>
								<th>Actions</th>
							</tr>
						</thead>
						<tbody>
							${filtered
								.map(
									(c) => `
								<tr>
									<td><strong>${escapeHtml(c.fullName)}</strong></td>
									<td>${escapeHtml(c.email)}</td>
									<td class="num">${escapeHtml(c.phone)}</td>
									<td class="mono">${escapeHtml(c.idProofNumber)}</td>
									<td>${escapeHtml(c.address || "—")}</td>
									<td>
										<div class="actions-cell">
											<button class="btn btn-secondary btn-sm" data-edit-customer="${c.id}" type="button">Edit</button>
											<button class="btn btn-danger btn-sm" data-delete-customer="${c.id}" type="button">Delete</button>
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

	container.querySelector("#customerSearchInput")?.addEventListener("input", (e) => {
		drawCustomersView(container, customers, e.target.value);
	});

	container.querySelector("#addCustomerBtn")?.addEventListener("click", () =>
		openCustomerModal(container, null)
	);

	container.querySelectorAll("[data-edit-customer]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const customer = customers.find((c) => String(c.id) === btn.dataset.editCustomer);
			if (customer) openCustomerModal(container, customer);
		});
	});

	container.querySelectorAll("[data-delete-customer]").forEach((btn) => {
		btn.addEventListener("click", async () => {
			if (!confirm("Delete this customer? Customers with booking history cannot be deleted.")) return;
			try {
				await api.customers.remove(btn.dataset.deleteCustomer);
				showToast("Customer deleted.", "success");
				renderCustomers(container);
			} catch (err) {
				showToast(err.message, "error");
			}
		});
	});
}

function openCustomerModal(container, customer) {
	const isEdit = Boolean(customer);
	const body = openModal(
		isEdit ? `Edit ${customer.fullName}` : "Add New Customer",
		`
		<form id="customerForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="firstName">First Name</label>
					<input class="input" id="firstName" name="firstName" required value="${escapeHtml(customer?.firstName || "")}" />
					<span class="field-error" data-error-for="firstName"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="lastName">Last Name</label>
					<input class="input" id="lastName" name="lastName" required value="${escapeHtml(customer?.lastName || "")}" />
					<span class="field-error" data-error-for="lastName"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="email">Email</label>
					<input class="input" id="email" name="email" type="email" required value="${escapeHtml(customer?.email || "")}" />
					<span class="field-error" data-error-for="email"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="phone">Phone</label>
					<input class="input" id="phone" name="phone" required value="${escapeHtml(customer?.phone || "")}" />
					<span class="field-error" data-error-for="phone"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="idProofNumber">ID Proof Number</label>
					<input class="input" id="idProofNumber" name="idProofNumber" required value="${escapeHtml(customer?.idProofNumber || "")}" />
					<span class="field-error" data-error-for="idProofNumber"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="address">Address</label>
					<textarea class="textarea" id="address" name="address">${escapeHtml(customer?.address || "")}</textarea>
					<span class="field-error" data-error-for="address"></span>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelCustomerModal">Cancel</button>
				<button class="btn btn-primary" type="submit">${isEdit ? "Save Changes" : "Create Customer"}</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelCustomerModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#customerForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			firstName: form.firstName.value.trim(),
			lastName: form.lastName.value.trim(),
			email: form.email.value.trim(),
			phone: form.phone.value.trim(),
			idProofNumber: form.idProofNumber.value.trim(),
			address: form.address.value.trim() || null,
		};

		try {
			if (isEdit) {
				await api.customers.update(customer.id, payload);
				showToast("Customer updated.", "success");
			} else {
				await api.customers.create(payload);
				showToast("Customer created.", "success");
			}
			closeModal();
			renderCustomers(container);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}
