import { api } from "../api.js";
import { setApiStatus } from "../main.js";
import {
	escapeHtml,
	formatCurrency,
	formatDate,
	renderEmpty,
	renderError,
	renderLoading,
	statusBadge,
} from "../utils.js";

export async function renderDashboard(container) {
	renderLoading(container, "Loading property overview...");

	try {
		const [rooms, bookings, customers] = await Promise.all([
			api.rooms.getAll(),
			api.bookings.getAll(),
			api.customers.getAll(),
		]);
		setApiStatus(true);

		const totalRooms = rooms.length;
		const availableRooms = rooms.filter((r) => r.status === "AVAILABLE").length;
		const activeBookings = bookings.filter((b) =>
			["PENDING", "CONFIRMED", "CHECKED_IN"].includes(b.status)
		).length;
		const totalCustomers = customers.length;

		const recentBookings = [...bookings]
			.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
			.slice(0, 6);

		const roomBreakdown = ["AVAILABLE", "RESERVED", "OCCUPIED", "MAINTENANCE"].map((status) => ({
			status,
			count: rooms.filter((r) => r.status === status).length,
		}));

		container.innerHTML = `
			<section class="kpi-grid">
				<article class="kpi-card">
					<div class="kpi-label">Total Rooms</div>
					<div class="kpi-value">${totalRooms}</div>
					<div class="kpi-meta">${availableRooms} currently available</div>
				</article>
				<article class="kpi-card">
					<div class="kpi-label">Available Now</div>
					<div class="kpi-value">${availableRooms}</div>
					<div class="kpi-meta">${totalRooms > 0 ? Math.round((availableRooms / totalRooms) * 100) : 0}% of inventory</div>
				</article>
				<article class="kpi-card">
					<div class="kpi-label">Active Bookings</div>
					<div class="kpi-value">${activeBookings}</div>
					<div class="kpi-meta">${bookings.length} total reservations</div>
				</article>
				<article class="kpi-card">
					<div class="kpi-label">Registered Guests</div>
					<div class="kpi-value">${totalCustomers}</div>
					<div class="kpi-meta">Customer directory records</div>
				</article>
			</section>

			<section class="overview-grid">
				<div class="card">
					<div class="card-header">
						<h2 class="card-title">Recent Reservations</h2>
					</div>
					${
						recentBookings.length === 0
							? renderEmpty(
									"No reservations yet",
									"Create a booking in the Bookings tab to see live reservation activity."
							  )
							: `
						<div class="table-wrap">
							<table class="data-table">
								<thead>
									<tr>
										<th>Reference</th>
										<th>Guest</th>
										<th>Room</th>
										<th>Dates</th>
										<th>Total</th>
										<th>Status</th>
									</tr>
								</thead>
								<tbody>
									${recentBookings
										.map(
											(b) => `
										<tr>
											<td class="mono">${escapeHtml(b.bookingReference)}</td>
											<td>${escapeHtml(b.customerName)}</td>
											<td>Room ${escapeHtml(b.roomNumber)}</td>
											<td class="num">${formatDate(b.checkInDate)} &rarr; ${formatDate(b.checkOutDate)}</td>
											<td class="num">${formatCurrency(b.totalAmount)}</td>
											<td>${statusBadge(b.status)}</td>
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

				<div class="card">
					<div class="card-header">
						<h2 class="card-title">Room Status Summary</h2>
					</div>
					<div class="card-body">
						${
							totalRooms === 0
								? renderEmpty("No rooms configured", "Add rooms in the Rooms tab to track inventory.")
								: `
							<table class="data-table">
								<thead>
									<tr>
										<th>Status</th>
										<th>Count</th>
									</tr>
								</thead>
								<tbody>
									${roomBreakdown
										.map(
											(row) => `
										<tr>
											<td>${statusBadge(row.status)}</td>
											<td class="num">${row.count}</td>
										</tr>
									`
										)
										.join("")}
								</tbody>
							</table>
						`
						}
					</div>
				</div>
			</section>
		`;
	} catch (err) {
		setApiStatus(false);
		renderError(container, err.message, () => renderDashboard(container));
	}
}
