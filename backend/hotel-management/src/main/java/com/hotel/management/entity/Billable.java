package com.hotel.management.entity;

import java.math.BigDecimal;

public interface Billable {

	BigDecimal calculateTotalAmount();
}
