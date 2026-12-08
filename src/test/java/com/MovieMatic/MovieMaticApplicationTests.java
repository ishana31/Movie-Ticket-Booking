package com.MovieMatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.MovieMatic.controller.BookingController;
import com.MovieMatic.model.Booking;
import com.MovieMatic.model.Show;
import com.MovieMatic.model.User;
import com.MovieMatic.repository.BookingRepository;
import com.MovieMatic.service.BookingService;

@SpringBootTest
class MovieMaticApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void tieredRefundBoundariesCalculateCorrectRefundAndFee() {
		BookingRepository repository = mock(BookingRepository.class);
		BookingService service = createBookingService(repository);
		LocalDateTime now = LocalDateTime.of(2026, 6, 10, 12, 0, 0);
		User owner = createUser("alice@example.com");

		Booking overFourHours = createBooking(1L, owner, now.plusHours(4).plusSeconds(1), "A1,A2", 1000.0, Booking.STATUS_CONFIRMED);
		Booking exactlyFourHours = createBooking(2L, owner, now.plusHours(4), "B1", 1000.0, Booking.STATUS_CONFIRMED);
		Booking exactlyOneHour = createBooking(3L, owner, now.plusHours(1), "C1", 500.0, Booking.STATUS_CONFIRMED);
		Booking underOneHour = createBooking(4L, owner, now.plusMinutes(59).plusSeconds(59), "D1", 500.0, Booking.STATUS_CONFIRMED);
		Booking pastShow = createBooking(5L, owner, now.minusMinutes(10), "E1", 500.0, Booking.STATUS_CONFIRMED);

		when(repository.findById(1L)).thenReturn(Optional.of(overFourHours));
		when(repository.findById(2L)).thenReturn(Optional.of(exactlyFourHours));
		when(repository.findById(3L)).thenReturn(Optional.of(exactlyOneHour));
		when(repository.findById(4L)).thenReturn(Optional.of(underOneHour));
		when(repository.findById(5L)).thenReturn(Optional.of(pastShow));

		ResponseEntity<Map<String, Object>> over4Resp = service.previewCancellation(1L, "alice@example.com", now);
		assertEquals(HttpStatus.OK, over4Resp.getStatusCode());
		assertEquals(1000.0, over4Resp.getBody().get("totalPaid"));
		assertEquals(90, over4Resp.getBody().get("refundPercentage"));
		assertEquals(900.0, over4Resp.getBody().get("refundAmount"));
		assertEquals(100.0, over4Resp.getBody().get("cancellationFee"));

		ResponseEntity<Map<String, Object>> exact4Resp = service.previewCancellation(2L, "alice@example.com", now);
		assertEquals(HttpStatus.OK, exact4Resp.getStatusCode());
		assertEquals(50, exact4Resp.getBody().get("refundPercentage"));
		assertEquals(500.0, exact4Resp.getBody().get("refundAmount"));
		assertEquals(500.0, exact4Resp.getBody().get("cancellationFee"));

		ResponseEntity<Map<String, Object>> exact1Resp = service.previewCancellation(3L, "alice@example.com", now);
		assertEquals(HttpStatus.OK, exact1Resp.getStatusCode());
		assertEquals(50, exact1Resp.getBody().get("refundPercentage"));
		assertEquals(250.0, exact1Resp.getBody().get("refundAmount"));
		assertEquals(250.0, exact1Resp.getBody().get("cancellationFee"));

		assertEquals(HttpStatus.BAD_REQUEST, service.previewCancellation(4L, "alice@example.com", now).getStatusCode());
		assertEquals(HttpStatus.BAD_REQUEST, service.previewCancellation(5L, "alice@example.com", now).getStatusCode());

		ResponseEntity<Map<String, Object>> under1Resp = service.cancelBooking(4L, "alice@example.com", now);
		assertEquals(HttpStatus.BAD_REQUEST, under1Resp.getStatusCode());
		assertFalse(underOneHour.isCancelled());

		ResponseEntity<Map<String, Object>> pastResp = service.cancelBooking(5L, "alice@example.com", now);
		assertEquals(HttpStatus.BAD_REQUEST, pastResp.getStatusCode());
		assertFalse(pastShow.isCancelled());

		verify(repository, never()).save(any(Booking.class));
	}

	@Test
	void cancellationPreviewEndpointHandles200_400_403_404() throws Exception {
		BookingRepository repository = mock(BookingRepository.class);
		BookingService service = createBookingService(repository);
		MockMvc mockMvc = createMockMvc(service);

		User owner = createUser("owner@example.com");
		Booking activeBooking = createBooking(10L, owner, LocalDateTime.now().plusHours(6), "A1,A2", 500.0, Booking.STATUS_CONFIRMED);
		Booking cancelledBooking = createBooking(11L, owner, LocalDateTime.now().plusHours(6), "B1", 500.0, Booking.STATUS_CANCELLED);

		when(repository.findById(10L)).thenReturn(Optional.of(activeBooking));
		when(repository.findById(11L)).thenReturn(Optional.of(cancelledBooking));
		when(repository.findById(999L)).thenReturn(Optional.empty());

		mockMvc.perform(get("/user/bookings/10/cancellation-preview")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPaid").value(500.0))
				.andExpect(jsonPath("$.refundPercentage").value(90))
				.andExpect(jsonPath("$.refundAmount").value(450.0))
				.andExpect(jsonPath("$.cancellationFee").value(50.0));

		mockMvc.perform(get("/user/bookings/11/cancellation-preview")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/user/bookings/10/cancellation-preview")
				.principal(() -> "other@example.com"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/user/bookings/10/cancellation-preview"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/user/bookings/999/cancellation-preview")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isNotFound());
	}

	@Test
	void cancelEndpointPersistsStatusWithoutDeletingAndHandles400_403_409() throws Exception {
		BookingRepository repository = mock(BookingRepository.class);
		BookingService service = createBookingService(repository);
		MockMvc mockMvc = createMockMvc(service);

		User owner = createUser("owner@example.com");
		Booking eligibleBooking = createBooking(20L, owner, LocalDateTime.now().plusHours(6), "A1,A2", 500.0, Booking.STATUS_CONFIRMED);
		Booking tooLateBooking = createBooking(21L, owner, LocalDateTime.now().plusMinutes(30), "B2", 300.0, Booking.STATUS_CONFIRMED);
		Booking pastShowBooking = createBooking(22L, owner, LocalDateTime.now().minusHours(1), "C3", 300.0, Booking.STATUS_CONFIRMED);

		when(repository.findById(20L)).thenReturn(Optional.of(eligibleBooking));
		when(repository.findById(21L)).thenReturn(Optional.of(tooLateBooking));
		when(repository.findById(22L)).thenReturn(Optional.of(pastShowBooking));
		when(repository.findById(999L)).thenReturn(Optional.empty());
		when(repository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

		mockMvc.perform(post("/user/bookings/20/cancel"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/user/bookings/20/cancel")
				.principal(() -> "intruder@example.com"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/user/bookings/999/cancel")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/user/bookings/21/cancel")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/user/bookings/22/cancel")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/user/bookings/20/cancel")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bookingId").value(20))
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.cancelledAt").isNotEmpty())
				.andExpect(jsonPath("$.refundPercentage").value(90))
				.andExpect(jsonPath("$.refundAmount").value(450.0))
				.andExpect(jsonPath("$.cancellationFee").value(50.0))
				.andExpect(jsonPath("$.refundStatus").value("INITIATED"));

		assertEquals(Booking.STATUS_CANCELLED, eligibleBooking.getStatus());
		assertNotNull(eligibleBooking.getCancelledAt());
		assertEquals(450.0, eligibleBooking.getRefundAmount());
		assertEquals(50.0, eligibleBooking.getCancellationFee());
		verify(repository).save(eligibleBooking);
		verify(repository, never()).deleteById(any());
		verify(repository, never()).delete(any());

		mockMvc.perform(post("/user/bookings/20/cancel")
				.principal(() -> "owner@example.com"))
				.andExpect(status().isConflict());
	}

	@Test
	void cancelledBookingSeatsAreReleasedImmediatelyWhileConfirmedAndLegacySeatsRemainOccupied() {
		BookingRepository repository = mock(BookingRepository.class);
		BookingService service = createBookingService(repository);
		LocalDateTime now = LocalDateTime.of(2026, 6, 10, 12, 0, 0);
		User owner = createUser("owner@example.com");

		Show show = mockShow(now.plusHours(5));
		Booking confirmedBooking = createBookingWithShow(30L, owner, show, "A1,A2", 400.0, Booking.STATUS_CONFIRMED);
		Booking legacyNullStatusBooking = createBookingWithShow(31L, owner, show, "B1", 200.0, null);
		Booking toCancelBooking = createBookingWithShow(32L, owner, show, "C1,C2", 400.0, Booking.STATUS_CONFIRMED);

		when(repository.findByShow(show)).thenReturn(Arrays.asList(confirmedBooking, legacyNullStatusBooking, toCancelBooking));
		when(repository.findById(32L)).thenReturn(Optional.of(toCancelBooking));
		when(repository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

		List<String> occupiedBefore = service.getOccupiedSeats(show);
		assertTrue(occupiedBefore.containsAll(Arrays.asList("A1", "A2", "B1", "C1", "C2")));

		ResponseEntity<Map<String, Object>> cancelResp = service.cancelBooking(32L, "owner@example.com", now);
		assertEquals(HttpStatus.OK, cancelResp.getStatusCode());

		List<String> occupiedAfter = service.getOccupiedSeats(show);
		assertEquals(Arrays.asList("A1", "A2", "B1"), occupiedAfter);
		assertFalse(occupiedAfter.contains("C1"));
		assertFalse(occupiedAfter.contains("C2"));
	}

	private BookingService createBookingService(BookingRepository repository) {
		BookingService service = new BookingService();
		ReflectionTestUtils.setField(service, "bookingRepository", repository);
		return service;
	}

	private MockMvc createMockMvc(BookingService service) {
		BookingController controller = new BookingController();
		ReflectionTestUtils.setField(controller, "bookingService", service);
		return MockMvcBuilders.standaloneSetup(controller).build();
	}

	private User createUser(String email) {
		User user = new User();
		user.setEmail(email);
		return user;
	}

	private Show mockShow(LocalDateTime showStart) {
		Show show = mock(Show.class);
		when(show.getShowDate()).thenReturn(showStart.toLocalDate());
		when(show.getShowTime()).thenReturn(showStart.toLocalTime());
		return show;
	}

	private Booking createBooking(Long id, User user, LocalDateTime showStart, String seats, double totalAmount, String status) {
		return createBookingWithShow(id, user, mockShow(showStart), seats, totalAmount, status);
	}

	private Booking createBookingWithShow(Long id, User user, Show show, String seats, double totalAmount, String status) {
		Booking booking = new Booking();
		booking.setId(id);
		booking.setUser(user);
		booking.setShow(show);
		booking.setSeatNumbers(seats);
		booking.setTotalAmount(totalAmount);
		booking.setStatus(status);
		return booking;
	}

}
