package com.MovieMatic.controller;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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

import com.MovieMatic.dto.BookingRequest;
import com.MovieMatic.model.Booking;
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

@Controller
@RequestMapping("/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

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
    private CouponService couponService;
    
    @Autowired
    private UserRepository userRepository;
//
//    @GetMapping("/movies")
//    public String listMovies(Model model, @AuthenticationPrincipal UserDetails userDetails) {
//    	User user = userService.findByEmail(userDetails.getUsername());
//        model.addAttribute("user", user);
//        model.addAttribute("movies", movieService.getNowShowing());
//        model.addAttribute("topMovies", showService.getTop10MoviesByPrice());
//        model.addAttribute("newReleases", movieService.getNewReleases());
//        model.addAttribute("upcomingMovies", movieService.getUpcomingMovies());
//        return "user/movies";
//    }
    
    @GetMapping("/movies")
    public String listMovies(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("movies", movieService.getNowShowing());
        model.addAttribute("topMovies", movieService.getTop10ByShowPrice());
        model.addAttribute("newReleases", movieService.getNewReleases());
        model.addAttribute("upcomingMovies", movieService.getUpcomingMovies());
        return "user/movies";
    }
    
//    @GetMapping("/movies/genre/{genre}")
//    public String listMoviesByGenre(@PathVariable String genre, Model model, @AuthenticationPrincipal UserDetails userDetails) {
//        User user = userService.findByEmail(userDetails.getUsername());
//        model.addAttribute("userName", user.getName());
//        model.addAttribute("movies", movieService.getNowShowing());
//        model.addAttribute("topMovies", showService.getTop10MoviesByPrice());
//        model.addAttribute("newReleases", movieService.getNewReleases());
//        model.addAttribute("upcomingMovies", movieService.getUpcomingMovies());
//        model.addAttribute("filteredShows", showService.getShowsByGenre(genre));
//        model.addAttribute("selectedGenre", genre);
//        return "user/movies";
//    }
    
    @GetMapping("movies/filter-by-genre")
    @ResponseBody
    public List<Movie> filterMoviesByGenre(@RequestParam String genre) {
        if (genre.equalsIgnoreCase("All")) {
            return movieService.getAllMovies();
        } else {
            return movieService.getMoviesByGenre(genre);
        }
    }

    
    @GetMapping("/movies/top")
    public String topMovies(Model model) {
        model.addAttribute("movies", showService.getTop10MoviesByPrice());
        model.addAttribute("sectionTitle", "Top 10 Movies");
        return "user/movie-list";
    }
    
    @GetMapping("/movies/new")
    public String newReleases(Model model) {
        model.addAttribute("movies", movieService.getNewReleases());
        model.addAttribute("sectionTitle", "New Releases");
        return "user/movie-list";
    }
    
    @GetMapping("/movies/upcoming")
    public String upcomingMovies(Model model) {
        model.addAttribute("movies", movieService.getUpcomingMovies());
        model.addAttribute("sectionTitle", "Coming Soon");
        return "user/movie-list";
    }
    
//    @GetMapping("/movies/genre/{genre}")
//    public String moviesByGenre(@PathVariable String genre, Model model) {
//        model.addAttribute("movies", movieService.getMoviesByGenre(genre));
//        model.addAttribute("sectionTitle", genre + " Movies");
//        return "user/movie-list";
//    }

    @GetMapping("/movies/{id}/shows")
    public String listShows(@PathVariable Long id, Model model) {
        Movie movie = movieService.getMovieById(id);
        List<Show> shows = showService.getShowsByMovieId(id);
        model.addAttribute("movie", movie);
        model.addAttribute("shows", shows);
        return "user/shows";
    }

//    @GetMapping("/shows/{id}/book")
//    public String bookForm(@PathVariable Long id, Model model, 
//                          @AuthenticationPrincipal UserDetails userDetails) {
//        Show show = showService.getShowById(id);
//        User user = userService.findByEmail(userDetails.getUsername());
//        
//        model.addAttribute("show", show);
//        model.addAttribute("user", user);
//        return "user/movie-details";
////        return "user/book";
//    }
    
    @GetMapping("/book")
    public String bookFormByQuery(@RequestParam Long showId, Model model,
                                  @AuthenticationPrincipal UserDetails userDetails) {
        return bookForm(showId, model, userDetails);
    }

    @GetMapping("/movie-details/shows/{id}/book")
    public String bookForm(@PathVariable Long id, Model model, 
                          @AuthenticationPrincipal UserDetails userDetails) {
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
    
    @PostMapping("/movie-details/shows/{id}/book")
    public String bookSeats(@PathVariable Long id,
                           @RequestParam String seatNumbers,
                           @AuthenticationPrincipal UserDetails userDetails) {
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
    
    //Ticket PDF Generation
//    @GetMapping("/booking/download/{id}")
//    public void downloadTicket(@PathVariable Long id,
//                               @AuthenticationPrincipal UserDetails userDetails,
//                               HttpServletResponse response) throws Exception {
//        Booking booking = bookingService.getBookingById(id);
//        User user = userService.findByEmail(userDetails.getUsername());
//        if (booking == null || !booking.getUser().getId().equals(user.getId())) {
//            response.sendRedirect("/user/my-bookings");
//            return;
//        }
//        response.setContentType("application/pdf");
//        response.setHeader("Content-Disposition", "attachment; filename=ticket_" + id + ".pdf");
//
//        Document doc = new Document();
//        PdfWriter.getInstance(doc, response.getOutputStream());
//        doc.open();
//        doc.add(new Paragraph("🎬 MovieMatic Ticket"));
//        doc.add(new Paragraph("Movie: " + booking.getShow().getMovie().getTitle()));
//        doc.add(new Paragraph("Date: " + booking.getShow().getShowDate()));
//        doc.add(new Paragraph("Time: " + booking.getShow().getShowTime()));
//        doc.add(new Paragraph("Seats: " + booking.getSeatNumbers()));
//        doc.add(new Paragraph("Amount: ₹" + booking.getTotalAmount()));
//        doc.add(new Paragraph("Booked by: " + user.getName()));
//        doc.close();
//    }
    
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
        PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());
        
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

        // Add logo
//        Image logo = Image.getInstance(getClass().getResource("/static/images/logo.png"));
//        logo.scaleToFit(150, 50);
//        leftCell.addElement(logo);
//        leftCell.addElement(Chunk.NEWLINE);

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

        Booking booking = bookingService.getBookingById(id);
        User user = userService.findByEmail(userDetails.getUsername());
        if (booking != null && booking.getUser().getId().equals(user.getId())) {
            bookingService.deleteBooking(id);
        }
        return "redirect:/user/my-bookings";
    }
    
    
    //User profile crud
    @GetMapping("/profile")
    public String profile(Model model,
        @AuthenticationPrincipal UserDetails userDetails) {
      User u = userService.findByEmail(userDetails.getUsername());
      model.addAttribute("user", u);
      return "user/profile";
    }

//    @PostMapping("/profile/update")
//    public String updateProfile(@ModelAttribute User userForm,
//                                @AuthenticationPrincipal UserDetails userDetails) {
//      User u = userService.findByEmail(userDetails.getUsername());
//      u.setName(userForm.getName());
//      u.setPhone(userForm.getPhone());
//      userService.saveUser(u);
//      return "redirect:/user/profile?success";
//    }

//    @GetMapping("/profile")
//    public String showProfile(Model model, Principal principal) {
//        User user = userService.findByEmail(principal.getName());
//        model.addAttribute("user", user);
//        return "user-profile";
//    }

    @PostMapping("/profile/update")
    public String updateUserProfile(@ModelAttribute User updatedUser,
                                     @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                     Principal principal, RedirectAttributes redirectAttributes) {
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

//    @GetMapping("/my-bookings")
//    public String showBookings(Model model, Principal principal) {
//        User user = userService.findByEmail(principal.getName());
//        model.addAttribute("bookings", bookingService.getUserBookings(user));
//        return "my-bookings";
//    }

//    @GetMapping("/bookings/{id}/delete")
//    public String deleteBooking(@PathVariable Long id, Principal principal) {
//        bookingService.deleteBooking(id);
//        return "redirect:/user/my-bookings";
//    }

    @GetMapping("/bookings/{id}/download")
    public void downloadTicket(@PathVariable Long id, HttpServletResponse response) {
        bookingService.generatePdfTicket(id, response);
    }
    
    @PostMapping("/book")
    public String bookTicket(@ModelAttribute Booking booking, Principal principal) {
        Booking bookings = bookingService.getBookingById(booking.getId());
        return "redirect:/user/my-bookings";
    }
    
    
    @PostMapping("/coupons/validate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> validateCoupon(@RequestBody Map<String, Object> payload) {
        try {
            Object codeObj = payload.get("code") != null ? payload.get("code") : payload.get("couponCode");
            Object amountObj = payload.get("bookingAmount") != null ? payload.get("bookingAmount")
                    : (payload.get("totalAmount") != null ? payload.get("totalAmount") : payload.get("amount"));
            if (amountObj == null) {
                return ResponseEntity.badRequest().body(Map.of("valid", false, "message", "Booking amount is required."));
            }
            CouponService.DiscountResult result = couponService.validateCoupon(
                    codeObj != null ? codeObj.toString() : null, Double.parseDouble(amountObj.toString()));
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("valid", true);
            response.put("code", result.couponCode());
            response.put("discountAmount", result.discountAmount());
            response.put("finalAmount", result.finalAmount());
            response.put("message", String.format(Locale.US, "Coupon %s applied! You saved %.2f",
                    result.couponCode(), result.discountAmount()));
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("valid", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("valid", false, "message", CouponService.INVALID_OR_EXPIRED_MESSAGE));
        }
    }

    @PostMapping("/bookings")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createBooking(@RequestBody BookingRequest bookingRequest,
                                                             @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User not authenticated."));
        }
        try {
            User currentUser = userService.findByEmail(userDetails.getUsername());
            if (currentUser == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "User not found."));
            }
            if (bookingRequest == null || bookingRequest.getShowId() == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Show ID is required."));
            }
            Show show = showService.getShowById(bookingRequest.getShowId());
            if (show == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Show not found."));
            }
            Booking booking = bookingService.createBooking(
                    currentUser, show, bookingRequest.getSeatNumbers(), bookingRequest.getCouponCode());
            try {
                emailService.sendBookingConfirmationEmail(booking.getId(), currentUser.getEmail());
            } catch (Exception emailEx) {
                logger.warn("Failed to send booking confirmation email for booking {}: {}", booking.getId(), emailEx.getMessage());
            }
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("bookingId", booking.getId());
            response.put("totalAmount", booking.getTotalAmount());
            response.put("discountAmount", booking.getDiscountAmount());
            response.put("couponCode", booking.getCouponCode());
            response.put("message", "Booking successful!");
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Booking failed: " + e.getMessage()));
        }
    }
    
    
    @GetMapping("/shows/{showId}/occupied-seats")
    @ResponseBody
    public ResponseEntity<List<String>> getOccupiedSeats(@PathVariable Long showId) {
        Show show = showService.getShowById(showId);
        if (show == null) {
            return ResponseEntity.notFound().build();
        }

        List<String> occupiedSeats = bookingService.getOccupiedSeats(show); // should return e.g., ["A1", "B2"]
        return ResponseEntity.ok(occupiedSeats);
    }
    
    @GetMapping("/all-movies")
    public String getAllMovies(Model model, @AuthenticationPrincipal UserDetails userDetails) {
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