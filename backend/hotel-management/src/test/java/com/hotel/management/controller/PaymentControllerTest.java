package com.hotel.management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hotel.management.dto.PaymentRequest;
import com.hotel.management.dto.PaymentResponse;
import com.hotel.management.dto.RefundRequest;
import com.hotel.management.enums.PaymentMethod;
import com.hotel.management.enums.PaymentStatus;
import com.hotel.management.exception.DuplicateResourceException;
import com.hotel.management.exception.InvalidPaymentException;
import com.hotel.management.exception.ResourceNotFoundException;
import com.hotel.management.security.OwnershipService;
import com.hotel.management.service.PaymentService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@WithMockUser(roles = "ADMIN")
class PaymentControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PaymentService paymentService;

	@MockitoBean
	private OwnershipService ownershipService;

	private PaymentResponse samplePayment() {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 12, 0);
		return new PaymentResponse(
				100L, "TXN-1001", 10L, "BK-1001",
				new BigDecimal("250.00"), now, PaymentMethod.CREDIT_CARD, PaymentStatus.COMPLETED,
				null, null, "Deposit", now, now
		);
	}

	@Test
	void getPaymentsByBooking_returnsList() throws Exception {
		when(paymentService.getPaymentsByBooking(10L)).thenReturn(List.of(samplePayment()));

		mockMvc.perform(get("/api/payments/booking/10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(100))
				.andExpect(jsonPath("$[0].transactionReference").value("TXN-1001"))
				.andExpect(jsonPath("$[0].status").value("COMPLETED"));
	}

	@Test
	void getPaymentById_whenNotFound_returns404() throws Exception {
		when(paymentService.getPaymentById(999L))
				.thenThrow(new ResourceNotFoundException("Payment not found with ID: 999"));

		mockMvc.perform(get("/api/payments/999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("Payment not found with ID: 999"));
	}

	@Test
	void recordPayment_withValidPayload_returns201() throws Exception {
		when(paymentService.recordPayment(any(PaymentRequest.class))).thenReturn(samplePayment());

		String payload = """
				{
				  "bookingId": 10,
				  "transactionReference": "TXN-1001",
				  "amount": 250.00,
				  "paymentMethod": "CREDIT_CARD",
				  "status": "COMPLETED",
				  "notes": "Deposit"
				}
				""";

		mockMvc.perform(post("/api/payments")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(100))
				.andExpect(jsonPath("$.amount").value(250.00));
	}

	@Test
	void recordPayment_withInvalidPayload_returns400() throws Exception {
		String payload = """
				{
				  "transactionReference": "",
				  "amount": 0.00
				}
				""";

		mockMvc.perform(post("/api/payments")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.bookingId").exists())
				.andExpect(jsonPath("$.fieldErrors.transactionReference").exists())
				.andExpect(jsonPath("$.fieldErrors.amount").exists())
				.andExpect(jsonPath("$.fieldErrors.paymentMethod").exists());
	}

	@Test
	void recordPayment_whenDuplicateTxRef_returns409() throws Exception {
		when(paymentService.recordPayment(any(PaymentRequest.class)))
				.thenThrow(new DuplicateResourceException("Transaction reference already exists: TXN-1001"));

		String payload = """
				{
				  "bookingId": 10,
				  "transactionReference": "TXN-1001",
				  "amount": 250.00,
				  "paymentMethod": "CREDIT_CARD"
				}
				""";

		mockMvc.perform(post("/api/payments")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.message").value("Transaction reference already exists: TXN-1001"));
	}

	@Test
	void refundPayment_withValidPayload_returns201() throws Exception {
		LocalDateTime now = LocalDateTime.of(2026, 12, 1, 13, 0);
		PaymentResponse refund = new PaymentResponse(
				101L, "REF-1001", 10L, "BK-1001",
				new BigDecimal("100.00"), now, PaymentMethod.CREDIT_CARD, PaymentStatus.REFUNDED,
				100L, "TXN-1001", "Partial refund", now, now
		);
		when(paymentService.refundPayment(eq(100L), any(RefundRequest.class))).thenReturn(refund);

		String payload = """
				{
				  "transactionReference": "REF-1001",
				  "amount": 100.00,
				  "paymentMethod": "CREDIT_CARD",
				  "notes": "Partial refund"
				}
				""";

		mockMvc.perform(post("/api/payments/100/refund")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(101))
				.andExpect(jsonPath("$.status").value("REFUNDED"))
				.andExpect(jsonPath("$.originalPaymentId").value(100));
	}

	@Test
	void refundPayment_exceedingBalance_returns400() throws Exception {
		when(paymentService.refundPayment(eq(100L), any(RefundRequest.class)))
				.thenThrow(new InvalidPaymentException("Refund amount (500.00) exceeds remaining refundable amount (250.00)"));

		String payload = """
				{
				  "transactionReference": "REF-1002",
				  "amount": 500.00
				}
				""";

		mockMvc.perform(post("/api/payments/100/refund")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Refund amount (500.00) exceeds remaining refundable amount (250.00)"));
	}
}
