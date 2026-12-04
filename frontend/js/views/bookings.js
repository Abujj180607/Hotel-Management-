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

export async function renderBookings(container) {
	renderLoading(container, "Loading reservations...");

	try {
		const isCustomer = state.user?.role === "CUSTOMER";
		const bookingsPromise = isCustomer
			? state.user.customerId
				? api.bookings.getByCustomer(state.user.customerId)
				: Promise.resolve([])
			: api.bookings.getAll();
		const customersPromise = isCustomer ? Promise.resolve([]) : api.customers.getAll();

		const [bookings, customers, rooms] = await Promise.all([
			bookingsPromise,
			customersPromise,
			api.rooms.getAll(),
		]);
		setApiStatus(true);
		drawBookingsView(container, bookings, customers, rooms);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderBookings(container));
	}
}

function drawBookingsView(container, bookings, customers, rooms, titleSuffix = "") {
	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<input class="input" type="text" id="bookingRefSearch" placeholder="Booking ref (e.g. BK-...)" />
				<button class="btn btn-secondary btn-sm" id="searchByRefBtn" type="button">Find Ref</button>
				<select class="select" id="customerFilterSelect" aria-label="Filter by customer">
					<option value="">All Customers</option>
					${customers.map((c) => `<option value="${c.id}">${escapeHtml(c.fullName)}</option>`).join("")}
				</select>
				<button class="btn btn-secondary btn-sm" id="resetBookingsBtn" type="button">Reset</button>
			</div>
			<div class="filter-group">
				<button class="btn btn-secondary btn-sm" id="checkAvailModalBtn" type="button">Check Room Availability</button>
				<button class="btn btn-primary btn-sm" id="newBookingBtn" type="button">+ New Booking</button>
			</div>
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">Reservations (${bookings.length})${titleSuffix ? ` — ${escapeHtml(titleSuffix)}` : ""}</h2>
			</div>
			${
				bookings.length === 0
					? renderEmpty("No bookings found", "Create a new reservation or clear your search filter.")
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Reference</th>
								<th>Guest</th>
								<th>Room</th>
								<th>Check-In</th>
								<th>Check-Out</th>
								<th>Guests</th>
								<th>Total</th>
								<th>Status</th>
								<th>Actions</th>
							</tr>
						</thead>
						<tbody>
							${bookings
								.map(
									(b) => `
								<tr>
									<td class="mono">${escapeHtml(b.bookingReference)}</td>
									<td>${escapeHtml(b.customerName)}</td>
									<td>Room ${escapeHtml(b.roomNumber)} (${escapeHtml(b.roomType)})</td>
									<td class="num">${formatDate(b.checkInDate)}</td>
									<td class="num">${formatDate(b.checkOutDate)}</td>
									<td class="num">${b.numberOfGuests}</td>
									<td class="num">${formatCurrency(b.totalAmount)}</td>
									<td>${statusBadge(b.status)}</td>
									<td>
										<div class="actions-cell">
											${
												!["CANCELLED", "CHECKED_OUT"].includes(b.status)
													? `<button class="btn btn-secondary btn-sm" data-reschedule="${b.id}" type="button">Reschedule</button>`
													: ""
											}
											${
												["PENDING", "CONFIRMED"].includes(b.status)
													? `<button class="btn btn-danger btn-sm" data-cancel-booking="${b.id}" type="button">Cancel</button>`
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

	container.querySelector("#searchByRefBtn")?.addEventListener("click", async () => {
		const ref = container.querySelector("#bookingRefSearch").value.trim();
		if (!ref) {
			showToast("Enter a booking reference.", "error");
			return;
		}
		try {
			const booking = await api.bookings.getByReference(ref);
			drawBookingsView(container, [booking], customers, rooms, `Ref: ${ref}`);
		} catch (err) {
			showToast(err.message, "error");
		}
	});

	container.querySelector("#customerFilterSelect")?.addEventListener("change", async (e) => {
		const customerId = e.target.value;
		if (!customerId) {
			renderBookings(container);
			return;
		}
		try {
			const list = await api.bookings.getByCustomer(customerId);
			drawBookingsView(container, list, customers, rooms, "Filtered by Customer");
		} catch (err) {
			showToast(err.message, "error");
		}
	});

	container.querySelector("#resetBookingsBtn")?.addEventListener("click", () => renderBookings(container));
	container.querySelector("#newBookingBtn")?.addEventListener("click", () =>
		openCreateBookingModal(container, customers, rooms)
	);
	container.querySelector("#checkAvailModalBtn")?.addEventListener("click", () =>
		openAvailabilityModal(rooms)
	);

	container.querySelectorAll("[data-reschedule]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const booking = bookings.find((b) => String(b.id) === btn.dataset.reschedule);
			if (booking) openRescheduleModal(container, booking, rooms);
		});
	});

	container.querySelectorAll("[data-cancel-booking]").forEach((btn) => {
		btn.addEventListener("click", async () => {
			if (!confirm("Cancel this booking?")) return;
			try {
				await api.bookings.cancel(btn.dataset.cancelBooking);
				showToast("Booking cancelled.", "success");
				renderBookings(container);
			} catch (err) {
				showToast(err.message, "error");
			}
		});
	});
}

function openCreateBookingModal(container, customers, rooms) {
	const isCustomer = state.user?.role === "CUSTOMER";
	if ((!isCustomer && customers.length === 0) || rooms.length === 0) {
		showToast("Add at least one customer and one room before creating a booking.", "error");
		return;
	}
	if (isCustomer && !state.user?.customerId) {
		showToast("Your user account is not linked to a customer profile.", "error");
		return;
	}

	const customerFieldHtml = isCustomer
		? `<input type="hidden" id="customerId" name="customerId" value="${state.user.customerId}" />`
		: `<div class="form-field">
					<label class="form-label" for="customerId">Customer</label>
					<select class="select" id="customerId" name="customerId" required>
						${customers.map((c) => `<option value="${c.id}">${escapeHtml(c.fullName)} (${escapeHtml(c.email)})</option>`).join("")}
					</select>
					<span class="field-error" data-error-for="customerId"></span>
				</div>`;

	const body = openModal(
		"New Reservation",
		`
		<form id="createBookingForm">
			<div class="form-grid">
				${customerFieldHtml}
				<div class="form-field">
					<label class="form-label" for="roomId">Room</label>
					<select class="select" id="roomId" name="roomId" required>
						${rooms.map((r) => `<option value="${r.id}">Room ${escapeHtml(r.roomNumber)} — ${escapeHtml(r.roomType)} (${formatCurrency(r.pricePerNight)}/nt)</option>`).join("")}
					</select>
					<span class="field-error" data-error-for="roomId"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="checkInDate">Check-In Date</label>
					<input class="input" id="checkInDate" name="checkInDate" type="date" required />
					<span class="field-error" data-error-for="checkInDate"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="checkOutDate">Check-Out Date</label>
					<input class="input" id="checkOutDate" name="checkOutDate" type="date" required />
					<span class="field-error" data-error-for="checkOutDate"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="numberOfGuests">Number of Guests</label>
					<input class="input" id="numberOfGuests" name="numberOfGuests" type="number" min="1" value="1" required />
					<span class="field-error" data-error-for="numberOfGuests"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="bookingReference">Reference (Optional)</label>
					<input class="input" id="bookingReference" name="bookingReference" placeholder="Auto-generated if blank" />
					<span class="field-error" data-error-for="bookingReference"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="specialRequests">Special Requests</label>
					<textarea class="textarea" id="specialRequests" name="specialRequests"></textarea>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelBookingModal">Cancel</button>
				<button class="btn btn-primary" type="submit">Create Booking</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelBookingModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#createBookingForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			bookingReference: form.bookingReference.value.trim() || null,
			customerId: Number(form.customerId.value),
			roomId: Number(form.roomId.value),
			checkInDate: form.checkInDate.value,
			checkOutDate: form.checkOutDate.value,
			numberOfGuests: Number(form.numberOfGuests.value),
			specialRequests: form.specialRequests.value.trim() || null,
		};

		try {
			await api.bookings.create(payload);
			showToast("Booking created.", "success");
			closeModal();
			renderBookings(container);
		} catch (err) {
			if (err instanceof ApiError) applyFieldErrors(form, err.fieldErrors);
			showToast(err.message, "error");
		}
	});
}

function openRescheduleModal(container, booking, rooms) {
	const body = openModal(
		`Reschedule ${booking.bookingReference}`,
		`
		<form id="rescheduleForm">
			<div class="form-grid">
				<div class="form-field full">
					<label class="form-label" for="resRoomId">Room</label>
					<select class="select" id="resRoomId" name="roomId">
						${rooms.map((r) => `<option value="${r.id}" ${r.id === booking.roomId ? "selected" : ""}>Room ${escapeHtml(r.roomNumber)} (${escapeHtml(r.roomType)})</option>`).join("")}
					</select>
				</div>
				<div class="form-field">
					<label class="form-label" for="resCheckIn">New Check-In Date</label>
					<input class="input" id="resCheckIn" name="checkInDate" type="date" required value="${booking.checkInDate}" />
				</div>
				<div class="form-field">
					<label class="form-label" for="resCheckOut">New Check-Out Date</label>
					<input class="input" id="resCheckOut" name="checkOutDate" type="date" required value="${booking.checkOutDate}" />
				</div>
				<div class="form-field">
					<label class="form-label" for="resGuests">Guests</label>
					<input class="input" id="resGuests" name="numberOfGuests" type="number" min="1" value="${booking.numberOfGuests}" />
				</div>
				<div class="form-field full">
					<label class="form-label" for="resNotes">Special Requests</label>
					<textarea class="textarea" id="resNotes" name="specialRequests">${escapeHtml(booking.specialRequests || "")}</textarea>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelResModal">Cancel</button>
				<button class="btn btn-primary" type="submit">Save Changes</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelResModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#rescheduleForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		const payload = {
			roomId: Number(form.roomId.value),
			checkInDate: form.checkInDate.value,
			checkOutDate: form.checkOutDate.value,
			numberOfGuests: Number(form.numberOfGuests.value),
			specialRequests: form.specialRequests.value.trim() || null,
		};
		try {
			await api.bookings.reschedule(booking.id, payload);
			showToast("Booking rescheduled.", "success");
			closeModal();
			renderBookings(container);
		} catch (err) {
			showToast(err.message, "error");
		}
	});
}

function openAvailabilityModal(rooms) {
	const body = openModal(
		"Check Room Availability",
		`
		<form id="availCheckForm">
			<div class="form-grid">
				<div class="form-field full">
					<label class="form-label" for="chkRoomId">Room</label>
					<select class="select" id="chkRoomId" name="roomId" required>
						${rooms.map((r) => `<option value="${r.id}">Room ${escapeHtml(r.roomNumber)} (${escapeHtml(r.roomType)})</option>`).join("")}
					</select>
				</div>
				<div class="form-field">
					<label class="form-label" for="chkIn">Check-In Date</label>
					<input class="input" id="chkIn" name="checkInDate" type="date" required />
				</div>
				<div class="form-field">
					<label class="form-label" for="chkOut">Check-Out Date</label>
					<input class="input" id="chkOut" name="checkOutDate" type="date" required />
				</div>
			</div>
			<div id="availResultBox" style="margin-top: 14px;"></div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="closeAvailBtn">Close</button>
				<button class="btn btn-primary" type="submit">Check</button>
			</div>
		</form>
		`
	);

	body.querySelector("#closeAvailBtn")?.addEventListener("click", closeModal);
	const form = body.querySelector("#availCheckForm");
	const resultBox = body.querySelector("#availResultBox");

	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		try {
			const res = await api.bookings.checkAvailability(
				form.roomId.value,
				form.checkInDate.value,
				form.checkOutDate.value
			);
			resultBox.innerHTML = res.available
				? `<span class="badge badge-success">Available for ${escapeHtml(res.checkInDate)} to ${escapeHtml(res.checkOutDate)}</span>`
				: `<span class="badge badge-danger">Not available for selected dates</span>`;
		} catch (err) {
			showToast(err.message, "error");
		}
	});
}
