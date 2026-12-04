export const state = {
	currentView: "dashboard",
	apiOnline: null,
	user: null,
};

export const VIEW_META = {
	dashboard: {
		title: "Overview",
		subtitle: "Live property metrics and recent reservations",
	},
	rooms: {
		title: "Rooms",
		subtitle: "Manage room inventory, pricing, status, and date availability",
	},
	bookings: {
		title: "Bookings",
		subtitle: "Reservations, rescheduling, cancellations, and availability checks",
	},
	customers: {
		title: "Customers",
		subtitle: "Guest profiles, contact records, and identification",
	},
	payments: {
		title: "Payments & Billing",
		subtitle: "Booking-scoped payment ledger, settlements, and refunds",
	},
	employees: {
		title: "Employees",
		subtitle: "Staff directory, roles, and active roster",
	},
	users: {
		title: "User Management",
		subtitle: "Administrator account provisioning, roles, and access status",
	},
};
