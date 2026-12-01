package com.MovieMatic.controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.MovieMatic.dto.BookingResponse;
import com.MovieMatic.dto.CouponValidateRequest;
import com.MovieMatic.dto.CouponValidateResponse;
import com.MovieMatic.exception.CouponValidationException;
import com.MovieMatic.model.Booking;
import com.MovieMatic.model.Coupon;
import com.MovieMatic.model.Movie;
import com.MovieMatic.model.Show;
import com.MovieMatic.model.User;
import com.MovieMatic.repository.UserRepository;
import com.MovieMatic.service.BookingService;
import com.MovieMatic.service.CouponService;
import com.MovieMatic.service.EmailService;
import com.MovieMatic.service.MovieService;
import com.MovieMatic.service.ShowService;
import com.MovieMatic.service.UserService;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BarcodeQRCode;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;

/**
 * Controller managing customer-facing movie browsing, seat reservations,
 * coupon validation, and booking lifecycle.
 *
 * @author CodeFactoryAgent
 */
@Controller
@RequestMapping("/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private MovieService movieService;

    @Autowired
    private ShowService showService;

    @Autowired
    private UserService userService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CouponService couponService;

    @GetMapping("/movies")
    public String listMovies(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Fetching movies catalog for user: {}", userDetails != null ? userDetails.getUsername() : "guest");
        User user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("movies", movieService.getNowShowing());
        model.addAttribute("topMovies", movieService.getTop10ByShowPrice());
        model.addAttribute("newReleases", movieService.getNewReleases());
        model.addAttribute("upcomingMovies", movieService.getUpcomingMovies());
        return "user/movies";
    }

    @GetMapping("/movies/filter-by-genre")
    @ResponseBody
    public List<Movie> filterMoviesByGenre(@RequestParam String genre) {
        log.info("Filtering movies by genre: {}", genre);
        if (genre.equalsIgnoreCase("All")) {
            return movieService.getAllMovies();
        } else {
            return movieService.getMoviesByGenre(genre);
        }
    }

    @GetMapping("/movies/top")
    public String topMovies(Model model) {
        log.info("Fetching top 10 movies");
        model.addAttribute("movies", showService.getTop10MoviesByPrice());
        model.addAttribute("sectionTitle", "Top 10 Movies");
        return "user/movie-list";
    }

    @GetMapping("/movies/new")
    public String newReleases(Model model) {
        log.info("Fetching new release movies");
        model.addAttribute("movies", movieService.getNewReleases());
        model.addAttribute("sectionTitle", "New Releases");
        return "user/movie-list";
    }

    @GetMapping("/movies/upcoming")
    public String upcomingMovies(Model model) {
        log.info("Fetching upcoming movies");
        model.addAttribute("movies", movieService.getUpcomingMovies());
        model.addAttribute("sectionTitle", "Coming Soon");
        return "user/movie-list";
    }

    @GetMapping("/movies/{id}/shows")
    public String listShows(@PathVariable Long id, Model model) {
        log.info("Fetching shows for movie id: {}", id);
        Movie movie = movieService.getMovieById(id);
        List<Show> shows = showService.getShowsByMovieId(id);
        model.addAttribute("movie", movie);
        model.addAttribute("shows", shows);
        return "user/shows";
    }

    @GetMapping("/movie-details/shows/{id}/book")
    public String bookForm(@PathVariable Long id, Model model,
                          @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Loading booking form for show id: {}", id);
        Show show = showService.getShowById(id);
        User user = userService.findByEmail(userDetails.getUsername());
        Movie movie = show.getMovie();
        List<String> occupiedSeats = bookingService.getOccupiedSeats(show);
        model.addAttribute("show", show);
        model.addAttribute("movie", movie);
        model.addAttribute("user", user);
        model.addAttribute("occupiedSeats", occupiedSeats);
        return "user/book";
    }

    /**
     * Query-param endpoint supporting direct booking URL: /user/book?showId=1.
     *
     * @param showId identifier of the show to book
     * @param model UI model
     * @param userDetails authenticated user details
     * @return view name for booking page
     */
    @GetMapping("/book")
    public String bookFormWithParam(@RequestParam("showId") Long showId, Model model,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Loading booking page with query param showId: {}", showId);
        return bookForm(showId, model, userDetails);
    }

    @PostMapping("/movie-details/shows/{id}/book")
    public String bookSeats(@PathVariable Long id,
                           @RequestParam String seatNumbers,
                           @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Legacy form booking for show id: {}, seats: {}", id, seatNumbers);
        Show show = showService.getShowById(id);
        User user = userService.findByEmail(userDetails.getUsername());

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShow(show);
        booking.setSeatNumbers(seatNumbers);
        booking.setTotalAmount(show.getPrice() * seatNumbers.split(",").length);

        bookingService.saveBooking(booking);
        return "redirect:/user/my-bookings";
    }

    @GetMapping("/movie-details/{id}")
    public String getMovieDetails(@PathVariable Long id, Model model,
                          @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Fetching movie details for id: {}", id);
        Movie movie = movieService.getMovieById(id);
        List<Show> show = showService.getShowsByMovieId(movie.getId());
        User user = userService.findByEmail(userDetails.getUsername());

        model.addAttribute("shows", show);
        model.addAttribute("movie", movie);
        model.addAttribute("user", user);
        return "user/movie-details";
    }

    @GetMapping("/my-bookings")
    public String myBookings(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        log.info("Fetching booking history for user: {}", userDetails.getUsername());
        User user = userService.findByEmail(userDetails.getUsername());
        List<Booking> bookings = bookingService.getUserBookings(user);
        bookings.sort((b1, b2) -> b2.getBookingTime().compareTo(b1.getBookingTime()));
        model.addAttribute("bookings", bookings);
        model.addAttribute("user", user);
        return "user/my-bookings";
    }

    @GetMapping("/movies/image/{id}")
    @ResponseBody
    public byte[] getMovieImage(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        return movie.getPosterData();
    }

    @GetMapping("/movies/background/{id}")
    @ResponseBody
    public byte[] getMovieBackground(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        return movie.getBackgroundData();
    }

    @GetMapping("/booking/download/{id}")
    public void downloadTicket(@PathVariable Long id,
                              @AuthenticationPrincipal UserDetails userDetails,
                              HttpServletResponse response) throws Exception {
        Booking booking = bookingService.getBookingById(id);
        User user = userService.findByEmail(userDetails.getUsername());

        // Authorization check
        if (booking == null || !booking.getUser().getId().equals(user.getId())) {
            response.sendRedirect("/user/my-bookings");
            return;
        }

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=MovieMatic_Ticket_" + id + ".pdf");

        Document document = new Document(PageSize.A5.rotate());
        PdfWriter.getInstance(document, response.getOutputStream());

        document.open();

        // Add metadata
        document.addTitle("Namma Ticket - " + booking.getShow().getMovie().getTitle());
        document.addSubject("E-Ticket for NammaTickets");
        document.addKeywords("Movie, Ticket, Booking, Cinema");
        document.addAuthor("Namma Tickets");
        document.addCreator("Namma Tickets");

        // Create fonts
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, BaseColor.BLUE);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, BaseColor.DARK_GRAY);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12, BaseColor.BLACK);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.GRAY);

        // Create a table for layout
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3, 2});

        // Left column - Ticket details
        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.setPadding(20);

        // Add title
        leftCell.addElement(new Paragraph("E-TICKET", titleFont));
        leftCell.addElement(new Paragraph("Namma Ticket Cinemas", smallFont));
        leftCell.addElement(Chunk.NEWLINE);

        // Add movie details
        leftCell.addElement(new Paragraph("MOVIE DETAILS", headerFont));
        leftCell.addElement(new Paragraph(booking.getShow().getMovie().getTitle(), normalFont));
        leftCell.addElement(new Paragraph("Genre: " + booking.getShow().getMovie().getGenre(), smallFont));
        leftCell.addElement(Chunk.NEWLINE);

        // Add show details
        leftCell.addElement(new Paragraph("SHOW INFORMATION", headerFont));
        leftCell.addElement(new Paragraph("Date: " + booking.getShow().getShowDate(), normalFont));
        leftCell.addElement(new Paragraph("Time: " + booking.getShow().getShowTime(), normalFont));
        leftCell.addElement(new Paragraph("Screen: " + booking.getShow().getScreen(), normalFont));
        leftCell.addElement(Chunk.NEWLINE);

        // Add booking details
        leftCell.addElement(new Paragraph("BOOKING DETAILS", headerFont));
        leftCell.addElement(new Paragraph("Seats: " + booking.getSeatNumbers(), normalFont));
        leftCell.addElement(new Paragraph("Total: ₹" + booking.getTotalAmount(), normalFont));
        leftCell.addElement(new Paragraph("Booking ID: " + booking.getId(), smallFont));
        leftCell.addElement(Chunk.NEWLINE);

        // Right column - QR code and barcode
        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setPadding(20);
        rightCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        // Generate QR code
        String qrData = "BookingID:" + booking.getId() +
                       "|Movie:" + booking.getShow().getMovie().getTitle() +
                       "|Show:" + booking.getShow().getShowDate() + " " + booking.getShow().getShowTime() +
                       "|Seats:" + booking.getSeatNumbers();

        BarcodeQRCode qrCode = new BarcodeQRCode(qrData, 300, 300, null);
        Image qrCodeImage = qrCode.getImage();
        qrCodeImage.scaleToFit(200, 200);
        rightCell.addElement(qrCodeImage);
        rightCell.addElement(Chunk.NEWLINE);

        // Add cells to table
        table.addCell(leftCell);
        table.addCell(rightCell);

        // Add table to document
        document.add(table);

        document.close();
    }

    @GetMapping("/booking/cancel/{id}")
    public String cancelBooking(@PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Cancelling booking id: {} by user: {}", id, userDetails.getUsername());
        Booking booking = bookingService.getBookingById(id);
        User user = userService.findByEmail(userDetails.getUsername());
        if (booking != null && booking.getUser().getId().equals(user.getId())) {
            bookingService.deleteBooking(id);
        }
        return "redirect:/user/my-bookings";
    }

    @GetMapping("/profile")
    public String profile(Model model,
        @AuthenticationPrincipal UserDetails userDetails) {
      User u = userService.findByEmail(userDetails.getUsername());
      model.addAttribute("user", u);
      return "user/profile";
    }

    @PostMapping("/profile/update")
    public String updateUserProfile(@ModelAttribute User updatedUser,
                                     @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                     Principal principal, RedirectAttributes redirectAttributes) {
        log.info("Updating user profile for: {}", principal.getName());
        return userService.updateUserProfile(updatedUser, imageFile, principal, redirectAttributes);
    }

    @GetMapping("/image/{id}")
    public ResponseEntity<byte[]> getUserImage(@PathVariable Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isPresent() && userOpt.get().getProfileImage() != null) {
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .body(userOpt.get().getProfileImage());
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/bookings/{id}/download")
    public void downloadTicket(@PathVariable Long id, HttpServletResponse response) {
        log.info("Generating and downloading PDF ticket for booking id: {}", id);
        bookingService.generatePdfTicket(id, response);
    }

    @PostMapping("/book")
    public String bookTicket(@ModelAttribute Booking booking, Principal principal) {
        log.info("Processing ticket booking submission for principal: {}", principal != null ? principal.getName() : "anonymous");
        return "redirect:/user/my-bookings";
    }

    /**
     * Validates a promotional coupon against an order amount in real-time.
     *
     * @param request validation payload with coupon code and total amount
     * @return 200 OK with discount details if valid, or 400 Bad Request with failure message
     */
    @PostMapping("/coupons/validate")
    @ResponseBody
    public ResponseEntity<?> validateCoupon(@RequestBody CouponValidateRequest request) {
        log.info("REST endpoint /user/coupons/validate invoked with code: {}",
                request != null ? request.getCode() : "null");
        if (request == null || request.getCode() == null || request.getCode().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid or expired coupon code"));
        }

        try {
            CouponValidateResponse response = couponService.validateCoupon(
                    request.getCode(),
                    request.getTotalAmount() != null ? request.getTotalAmount() : 0.0
            );
            return ResponseEntity.ok(response);
        } catch (CouponValidationException e) {
            log.warn("Coupon validation failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error validating coupon: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid or expired coupon code"));
        }
    }

    /**
     * Creates a new ticket booking reservation.
     * Recalculates discounts server-side using the coupon engine to prevent price tampering.
     *
     * @param bookingData JSON payload containing showId, seatNumbers, and optional couponCode
     * @param userDetails authenticated user details
     * @return 200 OK with bookingId, totalAmount, and discountAmount
     */
    @PostMapping("/bookings")
    @Transactional
    public ResponseEntity<?> createBooking(@RequestBody Map<String, Object> bookingData,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        log.info("REST endpoint /user/bookings invoked by user: {}",
                userDetails != null ? userDetails.getUsername() : "anonymous");
        try {
            if (userDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User not authenticated"));
            }

            User currentUser = userService.findByEmail(userDetails.getUsername());
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User not found"));
            }

            if (bookingData == null || !bookingData.containsKey("showId") || !bookingData.containsKey("seatNumbers")) {
                return ResponseEntity.badRequest().body(Map.of("message", "Incomplete booking details provided"));
            }

            Long showId = Long.valueOf(bookingData.get("showId").toString());
            Show show = showService.getShowById(showId);
            if (show == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Show not found"));
            }

            String seatNumbers = (String) bookingData.get("seatNumbers");
            if (seatNumbers == null || seatNumbers.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Please select at least one seat"));
            }

            String[] requestedSeats = seatNumbers.split(",");
            double baseTotalAmount = show.getPrice() * requestedSeats.length;

            String couponCode = null;
            if (bookingData.containsKey("couponCode") && bookingData.get("couponCode") != null) {
                String candidateCode = bookingData.get("couponCode").toString().trim();
                if (!candidateCode.isEmpty()) {
                    couponCode = candidateCode;
                }
            }

            double discountAmount = 0.0;
            double finalAmount = baseTotalAmount;

            if (couponCode != null) {
                try {
                    Coupon appliedCoupon = couponService.applyCouponForBooking(couponCode, baseTotalAmount);
                    discountAmount = couponService.calculateDiscount(appliedCoupon, baseTotalAmount);
                    finalAmount = Math.max(0.0, Math.round((baseTotalAmount - discountAmount) * 100.0) / 100.0);
                    couponCode = appliedCoupon.getCode();
                } catch (CouponValidationException e) {
                    log.warn("Coupon application failed during booking creation: {}", e.getMessage());
                    return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
                }
            }

            Booking booking = new Booking();
            booking.setUser(currentUser);
            booking.setShow(show);
            booking.setSeatNumbers(seatNumbers);
            booking.setCouponCode(couponCode);
            booking.setDiscountAmount(discountAmount);
            booking.setTotalAmount(finalAmount);
            booking.setBookingTime(LocalDateTime.now());

            bookingService.saveBooking(booking);

            // Send confirmation email asynchronously / best-effort
            try {
                emailService.sendBookingConfirmationEmail(booking.getId(), currentUser.getEmail());
            } catch (Exception ex) {
                log.warn("Failed sending confirmation email for booking id {}: {}", booking.getId(), ex.getMessage());
            }

            log.info("Booking persisted successfully with ID={}, totalAmount={}, discountAmount={}",
                    booking.getId(), booking.getTotalAmount(), booking.getDiscountAmount());

            return ResponseEntity.ok(new BookingResponse(booking.getId(), booking.getTotalAmount(), booking.getDiscountAmount()));
        } catch (Exception e) {
            log.error("Booking creation failed: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Booking failed: " + e.getMessage()));
        }
    }

    @GetMapping("/shows/{showId}/occupied-seats")
    @ResponseBody
    public ResponseEntity<List<String>> getOccupiedSeats(@PathVariable Long showId) {
        log.info("Fetching occupied seats for show id: {}", showId);
        Show show = showService.getShowById(showId);
        if (show == null) {
            return ResponseEntity.notFound().build();
        }

        List<String> occupiedSeats = bookingService.getOccupiedSeats(show);
        return ResponseEntity.ok(occupiedSeats);
    }

    @GetMapping("/all-movies")
    public String getAllMovies(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Accessing all movies view");
        User user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        return "user/all-movies";
    }

    @GetMapping("/about")
    public String getAbout(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        return "user/about";
    }

    @GetMapping("/contact")
    public String getContact(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        return "user/contact";
    }
}
