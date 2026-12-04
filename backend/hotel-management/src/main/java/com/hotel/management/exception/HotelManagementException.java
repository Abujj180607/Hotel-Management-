package com.hotel.management.exception;

public abstract class HotelManagementException extends RuntimeException {

	protected HotelManagementException(String message) {
		super(message);
	}

	protected HotelManagementException(String message, Throwable cause) {
		super(message, cause);
	}
}
