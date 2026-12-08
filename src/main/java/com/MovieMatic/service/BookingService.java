package com.MovieMatic.service;

import java.awt.Color;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.MovieMatic.model.Booking;
import com.MovieMatic.model.Show;
import com.MovieMatic.model.User;
import com.MovieMatic.repository.BookingRepository;
// Corrected iText imports
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import jakarta.servlet.http.HttpServletResponse;

@Service
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    public void saveBooking(Booking booking) {
        bookingRepository.save(booking);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public List<Booking> getUserBookings(User user) {
        return bookingRepository.findByUser(user);
    }

    
    
    public List<String> getOccupiedSeats(Show show) {
        List<Booking> bookings = bookingRepository.findByShow(show);

        List<String> occupied = new ArrayList<>();
        for (Booking booking : bookings) {
            if (booking.isCancelled()) {
                continue;
            }
            if (booking.getSeatNumbers() == null || booking.getSeatNumbers().isBlank()) {
                continue;
            }
            String[] seats = booking.getSeatNumbers().split(","); // e.g., "A1,B2"
            for (String seat : seats) {
                String trimmed = seat.trim();
                if (!trimmed.isEmpty()) {
                    occupied.add(trimmed);
                }
            }
        }
        return occupied;
    }
    
    
//    public List<String> getOccupiedSeats(Show show) {
//        List<Booking> bookings = bookingRepository.findByShow(show);
//        List<String> occupied = new ArrayList<>();
//
//        for (Booking b : bookings) {
//            String[] seats = b.getSeatNumbers().split(",");
//            occupied.addAll(Arrays.asList(seats));
//        }
//        return occupied;
//    }

    public long getTotalBookingsCount() {
        return bookingRepository.count();
    }

    public double getTotalRevenue() {
        Double totalAmount = bookingRepository.sumTotalAmount();
        return totalAmount != null ? totalAmount.doubleValue() : 0.0;
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id).orElse(null);
    }
    
    public void deleteByShowId(Long showId) {
        bookingRepository.deleteByShowId(showId);
    }
    

//    public void deleteBooking(Long id) {
//        bookingRepository.deleteById(id);
//    }	
//    
   

    public void generatePdfTicket(Long bookingId, HttpServletResponse response) {
        try {
            Booking booking = bookingRepository.findById(bookingId)
                                .orElseThrow(() -> new RuntimeException("Booking not found with ID: " + bookingId));

            // Ensure show and movie are loaded (might need @Transactional or eager fetching)
            Show show = booking.getShow();
            if (show == null || show.getMovie() == null) {
                throw new RuntimeException("Booking details (Show or Movie) are incomplete.");
            }

            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=ticket_" + bookingId + ".pdf");

            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            // Fonts
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.BLUE);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.DARK_GRAY);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);


            // Title
            Paragraph title = new Paragraph("🎬 Movie Ticket", titleFont);
            title.setAlignment(Paragraph.ALIGN_CENTER);
            document.add(title);

            document.add(new Paragraph(" ")); // Spacer

            // Create a table for booking details
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(80); // Set table width to 80% of page width
            table.setSpacingBefore(10f); // Space before table
            table.setSpacingAfter(10f); // Space after table
            table.setHorizontalAlignment(Element.ALIGN_CENTER); // Center the table

            // Table Headers (Optional, but good for clarity)
            // table.addCell(getCell("Detail", PdfPCell.ALIGN_LEFT, headerFont));
            // table.addCell(getCell("Value", PdfPCell.ALIGN_LEFT, headerFont));

            // Booking Details
            table.addCell(getCell("Booking ID:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell(String.valueOf(booking.getId()), PdfPCell.ALIGN_LEFT, cellFont));

            table.addCell(getCell("Movie Title:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell(show.getMovie().getTitle(), PdfPCell.ALIGN_LEFT, cellFont));

            table.addCell(getCell("Theater:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell(show.getScreen(), PdfPCell.ALIGN_LEFT, cellFont));

            // Format Date & Time
            String formattedDateTime = show.getShowDate().format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))
                                     + " at " + show.getShowTime().format(DateTimeFormatter.ofPattern("hh:mm a"));
            table.addCell(getCell("Date & Time:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell(formattedDateTime, PdfPCell.ALIGN_LEFT, cellFont));

            table.addCell(getCell("Seats:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell(booking.getSeatNumbers(), PdfPCell.ALIGN_LEFT, cellFont));

            table.addCell(getCell("Total Price:", PdfPCell.ALIGN_LEFT, headerFont));
            table.addCell(getCell("₹" + String.format("%.2f", booking.getTotalAmount()), PdfPCell.ALIGN_LEFT, cellFont));

            document.add(table);

            document.add(new Paragraph(" ")); // Spacer
            document.add(new Paragraph("Please arrive at least 15 minutes early.", subFont));
            document.add(new Paragraph("Enjoy your movie!", subFont));

            document.close();
        } catch (IOException e) {
            throw new RuntimeException("Error generating PDF: " + e.getMessage(), e);
        } catch (Exception e) { 
            throw new RuntimeException("An unexpected error occurred while generating PDF: " + e.getMessage(), e);
        }
    }


    private PdfPCell getCell(String text, int alignment, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(8);
        cell.setHorizontalAlignment(alignment);
        cell.setBorder(PdfPCell.NO_BORDER); 
        return cell;
    }

	public void deleteBooking(Long id) {
		bookingRepository.deleteById(id);
	}

    public ResponseEntity<Map<String, Object>> previewCancellation(Long bookingId, String principalName) {
        return previewCancellation(bookingId, principalName, LocalDateTime.now());
    }

    public ResponseEntity<Map<String, Object>> previewCancellation(Long bookingId, String principalName, LocalDateTime now) {
        if (principalName == null || principalName.isBlank()) {
            return errorResponse(HttpStatus.FORBIDDEN, "Unauthorized access.");
        }
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        ResponseEntity<Map<String, Object>> error = validateCancellationAccess(booking, principalName, HttpStatus.BAD_REQUEST);
        if (error != null) {
            return error;
        }
        Integer refundPercentage = resolveRefundPercentage(booking, now);
        if (refundPercentage == null) {
            return errorResponse(HttpStatus.BAD_REQUEST, "Booking is not eligible for cancellation less than 1 hour before show start or after the show has started.");
        }
        double[] amounts = calculateRefundAmounts(booking.getTotalAmount(), refundPercentage);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bookingId", booking.getId());
        body.put("status", booking.getStatus() != null ? booking.getStatus() : Booking.STATUS_CONFIRMED);
        body.put("eligible", true);
        body.put("totalPaid", amounts[0]);
        body.put("refundPercentage", refundPercentage);
        body.put("refundAmount", amounts[1]);
        body.put("cancellationFee", amounts[2]);
        return ResponseEntity.ok(body);
    }

    @Transactional
    public ResponseEntity<Map<String, Object>> cancelBooking(Long bookingId, String principalName) {
        return cancelBooking(bookingId, principalName, LocalDateTime.now());
    }

    @Transactional
    public ResponseEntity<Map<String, Object>> cancelBooking(Long bookingId, String principalName, LocalDateTime now) {
        if (principalName == null || principalName.isBlank()) {
            return errorResponse(HttpStatus.FORBIDDEN, "Unauthorized access.");
        }
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        ResponseEntity<Map<String, Object>> error = validateCancellationAccess(booking, principalName, HttpStatus.CONFLICT);
        if (error != null) {
            return error;
        }
        Integer refundPercentage = resolveRefundPercentage(booking, now);
        if (refundPercentage == null) {
            return errorResponse(HttpStatus.BAD_REQUEST, "Booking cannot be cancelled less than 1 hour before show start or after the show has started.");
        }
        double[] amounts = calculateRefundAmounts(booking.getTotalAmount(), refundPercentage);
        booking.setStatus(Booking.STATUS_CANCELLED);
        booking.setCancelledAt(now);
        booking.setRefundAmount(amounts[1]);
        booking.setCancellationFee(amounts[2]);
        booking.setRefundStatus("INITIATED");
        bookingRepository.save(booking);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("bookingId", booking.getId());
        body.put("status", booking.getStatus());
        body.put("cancelledAt", booking.getCancelledAt().toString());
        body.put("seatNumbers", booking.getSeatNumbers());
        body.put("totalPaid", amounts[0]);
        body.put("refundPercentage", refundPercentage);
        body.put("refundAmount", booking.getRefundAmount());
        body.put("cancellationFee", booking.getCancellationFee());
        body.put("refundStatus", booking.getRefundStatus());
        body.put("message", "Booking cancelled successfully.");
        return ResponseEntity.ok(body);
    }

    private ResponseEntity<Map<String, Object>> validateCancellationAccess(Booking booking, String principalName, HttpStatus cancelledStatus) {
        if (booking == null) {
            return errorResponse(HttpStatus.NOT_FOUND, "Booking not found.");
        }
        if (!isBookingOwnedBy(booking, principalName)) {
            return errorResponse(HttpStatus.FORBIDDEN, "You are not authorized to access this booking.");
        }
        if (booking.isCancelled()) {
            return errorResponse(cancelledStatus, "Booking is already cancelled.");
        }
        return null;
    }

    private double[] calculateRefundAmounts(double totalAmount, int refundPercentage) {
        BigDecimal totalPaid = BigDecimal.valueOf(totalAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal refundAmount = totalPaid.multiply(BigDecimal.valueOf(refundPercentage))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal cancellationFee = totalPaid.subtract(refundAmount).setScale(2, RoundingMode.HALF_UP);
        return new double[] { totalPaid.doubleValue(), refundAmount.doubleValue(), cancellationFee.doubleValue() };
    }

    private Integer resolveRefundPercentage(Booking booking, LocalDateTime now) {
        Show show = booking.getShow();
        if (show == null || show.getShowDate() == null || show.getShowTime() == null) {
            return null;
        }
        Duration timeUntilShow = Duration.between(now, LocalDateTime.of(show.getShowDate(), show.getShowTime()));
        if (timeUntilShow.compareTo(Duration.ofHours(1)) < 0) {
            return null;
        }
        return timeUntilShow.compareTo(Duration.ofHours(4)) > 0 ? 90 : 50;
    }

    private boolean isBookingOwnedBy(Booking booking, String principalName) {
        if (booking == null || booking.getUser() == null || principalName == null || principalName.isBlank()) {
            return false;
        }
        String email = booking.getUser().getEmail();
        return email != null && principalName.trim().equalsIgnoreCase(email.trim());
    }

    private ResponseEntity<Map<String, Object>> errorResponse(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message, "status", status.value()));
    }
}