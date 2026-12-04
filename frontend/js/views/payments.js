import { api, ApiError } from "../api.js";
import { setApiStatus } from "../main.js";
import { state } from "../state.js";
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

const PAYMENT_METHODS = ["CASH", "CREDIT_CARD", "DEBIT_CARD", "UPI", "BANK_TRANSFER"];

export async function renderPayments(container, preselectedBookingId = null) {
	renderLoading(container, "Loading bookings for billing...");

	try {
		const isCustomer = state.user?.role === "CUSTOMER";
		const bookings = isCustomer
			? state.user.customerId
				? await api.bookings.getByCustomer(state.user.customerId)
				: []
			: await api.bookings.getAll();
		setApiStatus(true);

		const selectedId =
			preselectedBookingId || (bookings.length > 0 ? String(bookings[0].id) : "");

		let payments = [];
		if (selectedId) {
			payments = await api.payments.getByBooking(selectedId);
		}

		drawPaymentsView(container, bookings, selectedId, payments);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderPayments(container, preselectedBookingId));
	}
}

function drawPaymentsView(container, bookings, selectedBookingId, payments) {
	const selectedBooking = bookings.find((b) => String(b.id) === String(selectedBookingId));
	const role = state.user?.role;
	const canRecordPayment = role === "ADMIN" || role === "STAFF";
	const canRefundPayment = role === "ADMIN";

	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<select class="select" id="paymentBookingSelect" aria-label="Select booking">
					${
						bookings.length === 0
							? `<option value="">No bookings available</option>`
							: bookings
									.map(
										(b) => `
								<option value="${b.id}" ${String(b.id) === String(selectedBookingId) ? "selected" : ""}>
									${escapeHtml(b.bookingReference)} — ${escapeHtml(b.customerName)} (${formatCurrency(b.totalAmount)})
								</option>
							`
									)
									.join("")
					}
				</select>
			</div>
			${
				selectedBooking && canRecordPayment
					? `<button class="btn btn-primary btn-sm" id="recordPaymentBtn" type="button">+ Record Payment</button>`
					: ""
			}
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">
					${
						selectedBooking
							? `Payments for ${escapeHtml(selectedBooking.bookingReference)} (${payments.length})`
							: "Booking Payments"
					}
				</h2>
			</div>
			${
				!selectedBooking
					? renderEmpty(
							"No bookings available",
							"Create a booking first to record and manage payments."
					  )
					: payments.length === 0
					? renderEmpty(
							"No payments recorded",
							"Record a payment for this reservation using the button above."
					  )
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Transaction Ref</th>
								<th>Date</th>
								<th>Method</th>
								<th>Amount</th>
								<th>Status</th>
								<th>Notes</th>
								<th>Actions</th>
							</tr>
						</thead>
						<tbody>
							${payments
								.map(
									(p) => `
								<tr>
									<td class="mono">${escapeHtml(p.transactionReference)}</td>
									<td class="num">${formatDate(p.paymentDate)}</td>
									<td>${escapeHtml(p.paymentMethod)}</td>
									<td class="num">${formatCurrency(p.amount)}</td>
									<td>${statusBadge(p.status)}</td>
									<td>${escapeHtml(p.notes || "—")}</td>
									<td>
										<div class="actions-cell">
											${
												p.status === "COMPLETED" && canRefundPayment
													? `<button class="btn btn-secondary btn-sm" data-refund-payment="${p.id}" type="button">Refund</button>`
													: ""
											}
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

	container.querySelector("#paymentBookingSelect")?.addEventListener("change", (e) => {
		renderPayments(container, e.target.value);
	});

	container.querySelector("#recordPaymentBtn")?.addEventListener("click", () => {
		if (selectedBooking) openRecordPaymentModal(container, selectedBooking);
	});

	container.querySelectorAll("[data-refund-payment]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const payment = payments.find((p) => String(p.id) === btn.dataset.refundPayment);
			if (payment) openRefundModal(container, payment, selectedBooking.id);
		});
	});
}

function openRecordPaymentModal(container, booking) {
	const body = openModal(
		`Record Payment — ${booking.bookingReference}`,
		`
		<form id="recordPaymentForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="transactionReference">Transaction Reference</label>
					<input class="input" id="transactionReference" name="transactionReference" required placeholder="e.g. TXN-1001" />
					<span class="field-error" data-error-for="transactionReference"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="amount">Amount ($)</label>
					<input class="input" id="amount" name="amount" type="number" step="0.01" min="0.01" required value="${booking.totalAmount}" />
					<span class="field-error" data-error-for="amount"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="paymentMethod">Payment Method</label>
					<select class="select" id="paymentMethod" name="paymentMethod" required>
						${PAYMENT_METHODS.map((m) => `<option value="${m}">${m}</option>`).join("")}
					</select>
				</div>
				<div class="form-field">
					<label class="form-label" for="status">Status</label>
					<select class="select" id="status" name="status">
						<option value="COMPLETED">COMPLETED</option>
						<option value="PENDING">PENDING</option>
					</select>
				</div>
				<div class="form-field full">
					<label class="form-label" for="notes">Notes</label>
					<textarea class="textarea" id="notes" name="notes"></textarea>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelPayModal">Cancel</button>
				<button class="btn btn-primary" type="submit">Record Payment</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelPayModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#recordPaymentForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			bookingId: booking.id,
			transactionReference: form.transactionReference.value.trim(),
			amount: Number(form.amount.value),
			paymentMethod: form.paymentMethod.value,
			status: form.status.value,
			notes: form.notes.value.trim() || null,
		};

		try {
			await api.payments.record(payload);
			showToast("Payment recorded.", "success");
			closeModal();
			renderPayments(container, booking.id);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}

function openRefundModal(container, payment, bookingId) {
	const body = openModal(
		`Refund Payment — ${payment.transactionReference}`,
		`
		<form id="refundForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="refundTxRef">Refund Transaction Ref</label>
					<input class="input" id="refundTxRef" name="transactionReference" required placeholder="e.g. REF-1001" />
					<span class="field-error" data-error-for="transactionReference"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="refundAmount">Refund Amount ($)</label>
					<input class="input" id="refundAmount" name="amount" type="number" step="0.01" min="0.01" max="${payment.amount}" required value="${payment.amount}" />
					<span class="field-error" data-error-for="amount"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="refundMethod">Payment Method</label>
					<select class="select" id="refundMethod" name="paymentMethod">
						${PAYMENT_METHODS.map((m) => `<option value="${m}" ${payment.paymentMethod === m ? "selected" : ""}>${m}</option>`).join("")}
					</select>
				</div>
				<div class="form-field full">
					<label class="form-label" for="refundNotes">Notes</label>
					<textarea class="textarea" id="refundNotes" name="notes"></textarea>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelRefundModal">Cancel</button>
				<button class="btn btn-danger" type="submit">Issue Refund</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelRefundModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#refundForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			transactionReference: form.transactionReference.value.trim(),
			amount: Number(form.amount.value),
			paymentMethod: form.paymentMethod.value,
			notes: form.notes.value.trim() || null,
		};

		try {
			await api.payments.refund(payment.id, payload);
			showToast("Refund issued.", "success");
			closeModal();
			renderPayments(container, bookingId);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}
