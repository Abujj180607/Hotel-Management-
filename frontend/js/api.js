const API_BASE =
	window.location.port === "3000" || window.location.port === "5173"
		? "http://localhost:8080/api"
		: "/api";

export class ApiError extends Error {
	constructor(message, status, fieldErrors = {}) {
		super(message);
		this.name = "ApiError";
		this.status = status;
		this.fieldErrors = fieldErrors || {};
	}
}

function getCookie(name) {
	const prefix = `${name}=`;
	const parts = document.cookie ? document.cookie.split("; ") : [];
	for (const part of parts) {
		if (part.startsWith(prefix)) {
			return decodeURIComponent(part.slice(prefix.length));
		}
	}
	return null;
}

async function ensureCsrfToken() {
	let token = getCookie("XSRF-TOKEN");
	if (!token) {
		const res = await fetch(`${API_BASE}/auth/csrf`, {
			method: "GET",
			credentials: "include",
			headers: { Accept: "application/json" },
		});
		if (res.ok) {
			const data = await res.json();
			token = data?.token || getCookie("XSRF-TOKEN");
		}
	}
	return token;
}

async function request(path, options = {}) {
	const method = (options.method || "GET").toUpperCase();
	const headers = {
		"Content-Type": "application/json",
		Accept: "application/json",
		...(options.headers || {}),
	};

	if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method)) {
		const csrfToken = await ensureCsrfToken();
		if (csrfToken) {
			headers["X-XSRF-TOKEN"] = csrfToken;
		}
	}

	const config = {
		credentials: "include",
		...options,
		headers,
	};

	const response = await fetch(`${API_BASE}${path}`, config);

	if (response.status === 204) {
		return null;
	}

	const text = await response.text();
	const data = text ? JSON.parse(text) : null;

	if (!response.ok) {
		const message = data?.message || `Request failed with status ${response.status}`;
		const fieldErrors = data?.fieldErrors || {};
		throw new ApiError(message, response.status, fieldErrors);
	}

	return data;
}

export const api = {
	auth: {
		me: () => request("/auth/me"),
		csrf: () => request("/auth/csrf"),
		login: (username, password) =>
			request("/auth/login", { method: "POST", body: JSON.stringify({ username, password }) }),
		register: (payload) =>
			request("/auth/register", { method: "POST", body: JSON.stringify(payload) }),
		logout: () => request("/auth/logout", { method: "POST" }),
	},

	rooms: {
		getAll: () => request("/rooms"),
		getFiltered: (type, status) =>
			request(`/rooms?type=${encodeURIComponent(type)}&status=${encodeURIComponent(status)}`),
		getById: (id) => request(`/rooms/${id}`),
		getAvailable: (checkInDate, checkOutDate, minCapacity) => {
			const params = new URLSearchParams({ checkInDate, checkOutDate });
			if (minCapacity) params.set("minCapacity", String(minCapacity));
			return request(`/rooms/available?${params.toString()}`);
		},
		create: (payload) => request("/rooms", { method: "POST", body: JSON.stringify(payload) }),
		update: (id, payload) => request(`/rooms/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
		remove: (id) => request(`/rooms/${id}`, { method: "DELETE" }),
	},

	customers: {
		getAll: () => request("/customers"),
		getById: (id) => request(`/customers/${id}`),
		create: (payload) => request("/customers", { method: "POST", body: JSON.stringify(payload) }),
		update: (id, payload) => request(`/customers/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
		remove: (id) => request(`/customers/${id}`, { method: "DELETE" }),
	},

	bookings: {
		getAll: () => request("/bookings"),
		getById: (id) => request(`/bookings/${id}`),
		getByReference: (ref) => request(`/bookings/reference/${encodeURIComponent(ref)}`),
		getByCustomer: (customerId, status) => {
			const qs = status ? `?status=${encodeURIComponent(status)}` : "";
			return request(`/bookings/customer/${customerId}${qs}`);
		},
		checkAvailability: (roomId, checkInDate, checkOutDate) => {
			const params = new URLSearchParams({
				roomId: String(roomId),
				checkInDate,
				checkOutDate,
			});
			return request(`/bookings/availability?${params.toString()}`);
		},
		create: (payload) => request("/bookings", { method: "POST", body: JSON.stringify(payload) }),
		reschedule: (id, payload) =>
			request(`/bookings/${id}/reschedule`, { method: "PUT", body: JSON.stringify(payload) }),
		cancel: (id) => request(`/bookings/${id}/cancel`, { method: "PATCH" }),
	},

	payments: {
		getByBooking: (bookingId) => request(`/payments/booking/${bookingId}`),
		getById: (id) => request(`/payments/${id}`),
		record: (payload) => request("/payments", { method: "POST", body: JSON.stringify(payload) }),
		refund: (id, payload) => request(`/payments/${id}/refund`, { method: "POST", body: JSON.stringify(payload) }),
	},

	employees: {
		getAll: (role) => {
			const qs = role ? `?role=${encodeURIComponent(role)}` : "";
			return request(`/employees${qs}`);
		},
		getById: (id) => request(`/employees/${id}`),
		create: (payload) => request("/employees", { method: "POST", body: JSON.stringify(payload) }),
		update: (id, payload) => request(`/employees/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
		remove: (id) => request(`/employees/${id}`, { method: "DELETE" }),
	},

	users: {
		getAll: () => request("/users"),
		getById: (id) => request(`/users/${id}`),
		create: (payload) => request("/users", { method: "POST", body: JSON.stringify(payload) }),
		update: (id, payload) => request(`/users/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
	},
};
