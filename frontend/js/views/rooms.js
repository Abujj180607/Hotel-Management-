import { api, ApiError } from "../api.js";
import { setApiStatus } from "../main.js";
import { state } from "../state.js";
import {
	applyFieldErrors,
	clearFieldErrors,
	closeModal,
	escapeHtml,
	formatCurrency,
	openModal,
	renderEmpty,
	renderError,
	renderLoading,
	showToast,
	statusBadge,
} from "../utils.js";

const ROOM_TYPES = ["SINGLE", "DOUBLE", "DELUXE", "SUITE"];
const ROOM_STATUSES = ["AVAILABLE", "OCCUPIED", "RESERVED", "MAINTENANCE"];

export async function renderRooms(container) {
	renderLoading(container, "Loading room inventory...");

	try {
		const rooms = await api.rooms.getAll();
		setApiStatus(true);
		drawRoomsView(container, rooms);
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderRooms(container));
	}
}

function drawRoomsView(container, rooms, filterLabel = "") {
	const role = state.user?.role;
	const canManageRooms = role === "ADMIN" || role === "STAFF";
	const canDeleteRooms = role === "ADMIN";

	container.innerHTML = `
		<div class="toolbar">
			<div class="filter-group">
				<select class="select" id="roomTypeFilter" aria-label="Filter by room type">
					<option value="">All Types</option>
					${ROOM_TYPES.map((t) => `<option value="${t}">${t}</option>`).join("")}
				</select>
				<select class="select" id="roomStatusFilter" aria-label="Filter by room status">
					<option value="">All Statuses</option>
					${ROOM_STATUSES.map((s) => `<option value="${s}">${s}</option>`).join("")}
				</select>
				<button class="btn btn-secondary btn-sm" id="applyRoomFilterBtn" type="button">Filter</button>
				<button class="btn btn-secondary btn-sm" id="resetRoomFilterBtn" type="button">Reset</button>
			</div>
			<div class="filter-group">
				<input class="input" type="date" id="availCheckIn" aria-label="Availability check-in date" />
				<input class="input" type="date" id="availCheckOut" aria-label="Availability check-out date" />
				<input class="input" type="number" id="availCapacity" min="1" placeholder="Guests" style="width: 90px;" />
				<button class="btn btn-secondary btn-sm" id="findAvailRoomsBtn" type="button">Check Available</button>
				${canManageRooms ? `<button class="btn btn-primary btn-sm" id="addRoomBtn" type="button">+ Add Room</button>` : ""}
			</div>
		</div>

		<div class="card">
			<div class="card-header">
				<h2 class="card-title">Room Inventory (${rooms.length})${filterLabel ? ` — ${escapeHtml(filterLabel)}` : ""}</h2>
			</div>
			${
				rooms.length === 0
					? renderEmpty(
							"No rooms found",
							"Add a room or adjust your filter criteria."
					  )
					: `
				<div class="table-wrap">
					<table class="data-table">
						<thead>
							<tr>
								<th>Room #</th>
								<th>Type</th>
								<th>Floor</th>
								<th>Capacity</th>
								<th>Rate / Night</th>
								<th>Status</th>
								${canManageRooms ? `<th>Actions</th>` : ""}
							</tr>
						</thead>
						<tbody>
							${rooms
								.map(
									(r) => `
								<tr>
									<td class="mono">${escapeHtml(r.roomNumber)}</td>
									<td>${escapeHtml(r.roomType)}</td>
									<td class="num">${r.floor}</td>
									<td class="num">${r.capacity}</td>
									<td class="num">${formatCurrency(r.pricePerNight)}</td>
									<td>${statusBadge(r.status)}</td>
									${
										canManageRooms
											? `<td>
										<div class="actions-cell">
											<button class="btn btn-secondary btn-sm" data-edit-room="${r.id}" type="button">Edit</button>
											${canDeleteRooms ? `<button class="btn btn-danger btn-sm" data-delete-room="${r.id}" type="button">Delete</button>` : ""}
										</div>
									</td>`
											: ""
									}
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

	container.querySelector("#addRoomBtn")?.addEventListener("click", () => openRoomModal(container, null));

	container.querySelector("#applyRoomFilterBtn")?.addEventListener("click", async () => {
		const type = container.querySelector("#roomTypeFilter").value;
		const status = container.querySelector("#roomStatusFilter").value;
		if (!type || !status) {
			showToast("Select both room type and status to filter.", "error");
			return;
		}
		try {
			const filtered = await api.rooms.getFiltered(type, status);
			drawRoomsView(container, filtered, `${type} / ${status}`);
		} catch (err) {
			showToast(err.message, "error");
		}
	});

	container.querySelector("#resetRoomFilterBtn")?.addEventListener("click", () => renderRooms(container));

	container.querySelector("#findAvailRoomsBtn")?.addEventListener("click", async () => {
		const checkIn = container.querySelector("#availCheckIn").value;
		const checkOut = container.querySelector("#availCheckOut").value;
		const capacity = container.querySelector("#availCapacity").value;
		if (!checkIn || !checkOut) {
			showToast("Select both check-in and check-out dates.", "error");
			return;
		}
		try {
			const available = await api.rooms.getAvailable(checkIn, checkOut, capacity);
			drawRoomsView(container, available, `Available ${checkIn} to ${checkOut}`);
		} catch (err) {
			showToast(err.message, "error");
		}
	});

	container.querySelectorAll("[data-edit-room]").forEach((btn) => {
		btn.addEventListener("click", () => {
			const room = rooms.find((r) => String(r.id) === btn.dataset.editRoom);
			if (room) openRoomModal(container, room);
		});
	});

	container.querySelectorAll("[data-delete-room]").forEach((btn) => {
		btn.addEventListener("click", async () => {
			const id = btn.dataset.deleteRoom;
			if (!confirm("Delete this room? Rooms with booking history cannot be deleted.")) return;
			try {
				await api.rooms.remove(id);
				showToast("Room deleted.", "success");
				renderRooms(container);
			} catch (err) {
				showToast(err.message, "error");
			}
		});
	});
}

function openRoomModal(container, room) {
	const isEdit = Boolean(room);
	const body = openModal(
		isEdit ? `Edit Room ${room.roomNumber}` : "Add New Room",
		`
		<form id="roomForm">
			<div class="form-grid">
				<div class="form-field">
					<label class="form-label" for="roomNumber">Room Number</label>
					<input class="input" id="roomNumber" name="roomNumber" required value="${escapeHtml(room?.roomNumber || "")}" />
					<span class="field-error" data-error-for="roomNumber"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="roomType">Room Type</label>
					<select class="select" id="roomType" name="roomType" required>
						${ROOM_TYPES.map((t) => `<option value="${t}" ${room?.roomType === t ? "selected" : ""}>${t}</option>`).join("")}
					</select>
					<span class="field-error" data-error-for="roomType"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="pricePerNight">Price Per Night ($)</label>
					<input class="input" id="pricePerNight" name="pricePerNight" type="number" step="0.01" min="0.01" required value="${room?.pricePerNight ?? ""}" />
					<span class="field-error" data-error-for="pricePerNight"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="status">Status</label>
					<select class="select" id="status" name="status" required>
						${ROOM_STATUSES.map((s) => `<option value="${s}" ${room?.status === s ? "selected" : ""}>${s}</option>`).join("")}
					</select>
					<span class="field-error" data-error-for="status"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="floor">Floor</label>
					<input class="input" id="floor" name="floor" type="number" min="0" required value="${room?.floor ?? 1}" />
					<span class="field-error" data-error-for="floor"></span>
				</div>
				<div class="form-field">
					<label class="form-label" for="capacity">Capacity</label>
					<input class="input" id="capacity" name="capacity" type="number" min="1" required value="${room?.capacity ?? 2}" />
					<span class="field-error" data-error-for="capacity"></span>
				</div>
				<div class="form-field full">
					<label class="form-label" for="description">Description</label>
					<textarea class="textarea" id="description" name="description">${escapeHtml(room?.description || "")}</textarea>
					<span class="field-error" data-error-for="description"></span>
				</div>
			</div>
			<div class="form-actions">
				<button class="btn btn-secondary" type="button" id="cancelRoomModal">Cancel</button>
				<button class="btn btn-primary" type="submit">${isEdit ? "Save Changes" : "Create Room"}</button>
			</div>
		</form>
		`
	);

	body.querySelector("#cancelRoomModal")?.addEventListener("click", closeModal);
	const form = body.querySelector("#roomForm");
	form.addEventListener("submit", async (e) => {
		e.preventDefault();
		clearFieldErrors(form);
		const payload = {
			roomNumber: form.roomNumber.value.trim(),
			roomType: form.roomType.value,
			pricePerNight: Number(form.pricePerNight.value),
			status: form.status.value,
			floor: Number(form.floor.value),
			capacity: Number(form.capacity.value),
			description: form.description.value.trim() || null,
		};

		try {
			if (isEdit) {
				await api.rooms.update(room.id, payload);
				showToast("Room updated.", "success");
			} else {
				await api.rooms.create(payload);
				showToast("Room created.", "success");
			}
			closeModal();
			renderRooms(container);
		} catch (err) {
			if (err instanceof ApiError) {
				applyFieldErrors(form, err.fieldErrors);
			}
			showToast(err.message, "error");
		}
	});
}
