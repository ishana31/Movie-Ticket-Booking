package com.MovieMatic.controller;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.MovieMatic.model.Booking;
import com.MovieMatic.service.BookingService;

@Controller
public class BookingController {
	
	@Autowired
    private BookingService bookingService;

    @GetMapping("/admin/bookings")
    public String viewBookings(Model model) {
    	List<Booking> bookings = bookingService.getAllBookings();
        bookings.sort((b1, b2) -> b2.getBookingTime().compareTo(b1.getBookingTime()));
        model.addAttribute("bookings", bookings);
        return "admin/bookings";
    }

    @GetMapping("/admin/bookings/delete/{id}")
    public String deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
        return "redirect:/admin/bookings";
    }

    @GetMapping("/user/bookings/{bookingId}/cancellation-preview")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getCancellationPreview(
            @PathVariable Long bookingId,
            Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Unauthorized access.", "status", 403));
        }
        return bookingService.previewCancellation(bookingId, principal.getName());
    }

    @PostMapping("/user/bookings/{bookingId}/cancel")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cancelBooking(
            @PathVariable Long bookingId,
            Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Unauthorized access.", "status", 403));
        }
        return bookingService.cancelBooking(bookingId, principal.getName());
    }
}
