package com.kaamconnect.config;

import com.kaamconnect.crypto.BookingCryptoService;
import com.kaamconnect.crypto.EncryptedPayload;
import com.kaamconnect.entity.*;
import com.kaamconnect.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Idempotently seeds the 15 official KaamConnect service categories with reasonable
 * Indian market rates, plus optional demo accounts/workers/bookings on fresh databases.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final WorkerRepository workerRepository;
    private final BookingRepository bookingRepository;
    private final BookingMessageRepository messageRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final WorkerIncentiveRepository incentiveRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingCryptoService cryptoService;
    private final boolean seedDemoData;

    public DataInitializer(CategoryRepository categoryRepository,
                           UserRepository userRepository,
                           WorkerRepository workerRepository,
                           BookingRepository bookingRepository,
                           BookingMessageRepository messageRepository,
                           PaymentRepository paymentRepository,
                           ReviewRepository reviewRepository,
                           WorkerIncentiveRepository incentiveRepository,
                           NotificationRepository notificationRepository,
                           PasswordEncoder passwordEncoder,
                           BookingCryptoService cryptoService,
                           @Value("${kaamconnect.seed.demo-data:true}") boolean seedDemoData) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.workerRepository = workerRepository;
        this.bookingRepository = bookingRepository;
        this.messageRepository = messageRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.incentiveRepository = incentiveRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.cryptoService = cryptoService;
        this.seedDemoData = seedDemoData;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedCategories();
        seedAdmin();
        if (seedDemoData && workerRepository.count() == 0) {
            seedSampleMarketplace();
        }
    }

    private void seedCategories() {
        List<ServiceCategory> defaults = List.of(
                new ServiceCategory("Plumber",
                        "Pipe leak repairs, tap fittings, bathroom fixtures, tank cleaning & blockages.",
                        "bi-droplet-half", new BigDecimal("200"), new BigDecimal("400"),
                        "Usually charged per visit/job (₹200–₹500 for minor leaks or tap fixes).", 1),
                new ServiceCategory("Electrician",
                        "Switchboards, ceiling fans, LED lighting, MCB trips, inverter setup & wiring.",
                        "bi-lightning-charge-fill", new BigDecimal("200"), new BigDecimal("400"),
                        "Charged per point/task (₹150–₹350 for switches, fans, or minor wiring).", 1),
                new ServiceCategory("House Painter",
                        "Interior & exterior painting, putty, damp-proofing, texture walls & polish.",
                        "bi-paint-bucket", new BigDecimal("100"), new BigDecimal("175"),
                        "Typically billed per sq. ft. (₹12–₹35/sq. ft. with material) or daily wage (₹800–₹1,400/day).", 2),
                new ServiceCategory("AC Technician",
                        "Split/window AC servicing, foam-jet cleaning, gas top-up & PCB troubleshooting.",
                        "bi-snow2", new BigDecimal("300"), new BigDecimal("600"),
                        "Charged per service/task (₹315–₹625 for inspection or foam-jet cleaning; gas refills extra).", 1),
                new ServiceCategory("Vehicle Mechanic",
                        "Doorstep two-wheeler & car servicing, battery jumpstart, brakes & diagnostics.",
                        "bi-wrench-adjustable-circle", new BigDecimal("200"), new BigDecimal("500"),
                        "Billed per job/service (₹250–₹500 for basic two-wheeler labour; ₹500–₹1,500+ for cars).", 1),
                new ServiceCategory("Construction Worker",
                        "Masonry, plastering, tile laying, concrete repair & renovation helpers.",
                        "bi-bricks", new BigDecimal("75"), new BigDecimal("150"),
                        "Strictly billed as a daily shift (₹600–₹800/day for helpers; ₹900–₹1,200/day for masons).", 4),
                new ServiceCategory("House Cleaning",
                        "Deep kitchen & bathroom cleaning, sofa shampooing, move-in/move-out sanitizing.",
                        "bi-stars", new BigDecimal("150"), new BigDecimal("300"),
                        "Billed per session/room or full-home deep cleaning package (₹1,500–₹4,000+ per home).", 2),
                new ServiceCategory("Driver",
                        "On-demand city & outstation drivers for manual, automatic & luxury vehicles.",
                        "bi-car-front-fill", new BigDecimal("150"), new BigDecimal("250"),
                        "Minimum 2-to-4-hour booking slab (e.g., ₹300–₹500 for the first 2–4 hours).", 2),
                new ServiceCategory("Gardener",
                        "Lawn mowing, terrace garden upkeep, pruning, repotting & seasonal planting.",
                        "bi-flower1", new BigDecimal("100"), new BigDecimal("200"),
                        "Commonly hired on a half-day/full-day basis (₹600–₹1,000/day) or monthly visits.", 2),
                new ServiceCategory("Computer Technician",
                        "Laptop/desktop troubleshooting, OS installs, SSD upgrades & Wi-Fi networking.",
                        "bi-pc-display-horizontal", new BigDecimal("250"), new BigDecimal("500"),
                        "Billed per visit/diagnosis (₹300–₹600 for software/OS fixes; hardware parts extra).", 1),
                new ServiceCategory("Carpenter",
                        "Modular kitchen hinges, door locks, wardrobe repair & custom woodwork.",
                        "bi-hammer", new BigDecimal("200"), new BigDecimal("450"),
                        "Charged per repair job or daily shift (₹900–₹1,500/day for skilled carpenters).", 1),
                new ServiceCategory("Cook",
                        "Daily home meals, South & North Indian cooking, diet prep & small gatherings.",
                        "bi-egg-fried", new BigDecimal("150"), new BigDecimal("300"),
                        "Billed per meal/session or monthly household plan agreed before starting.", 2),
                new ServiceCategory("Tailor",
                        "Doorstep blouse stitching, suit alterations, curtains & custom fitting.",
                        "bi-scissors", new BigDecimal("150"), new BigDecimal("350"),
                        "Charged per garment stitching or alteration with upfront measurement quote.", 1),
                new ServiceCategory("Appliance Repair",
                        "Washing machine, fridge, microwave, RO purifier & geyser repair.",
                        "bi-cpu", new BigDecimal("250"), new BigDecimal("500"),
                        "Inspection charge ₹249–₹499; genuine spare parts billed separately with bill.", 1),
                new ServiceCategory("Other Services",
                        "Shifting help, TV wall mounting, pest prep, welding & custom home tasks.",
                        "bi-grid-3x3-gap-fill", new BigDecimal("150"), new BigDecimal("400"),
                        "Custom upfront estimate agreed transparently inside encrypted booking chat.", 1)
        );

        for (ServiceCategory cat : defaults) {
            if (!categoryRepository.existsByCategoryNameIgnoreCase(cat.getCategoryName())) {
                categoryRepository.save(cat);
            }
        }
    }

    private void seedAdmin() {
        String adminEmail = "admin@kaamconnect.in";
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User("KaamConnect Admin", adminEmail, "9800000001",
                    passwordEncoder.encode("Admin@123"), Role.ADMIN, "Hyderabad");
            userRepository.save(admin);
            log.info("Seeded default admin account: {} (change password in production)", adminEmail);
        }
    }

    private void seedSampleMarketplace() {
        User priya = userRepository.save(new User("Priya Nair", "priya@demo.in", "9845011223",
                passwordEncoder.encode("Customer@123"), Role.CUSTOMER, "Bengaluru"));
        User arjun = userRepository.save(new User("Arjun Mehta", "arjun@demo.in", "9820033445",
                passwordEncoder.encode("Customer@123"), Role.CUSTOMER, "Hyderabad"));

        notificationRepository.save(new Notification(arjun,
                "Welcome to KaamConnect! Your first booking gets 30% OFF automatically.", "/customer/search"));

        WorkerProfile ramesh = createWorker("Ramesh Sharma", "ramesh@demo.in", "9845123456", "Bengaluru",
                "Plumber", 9, new BigDecimal("250"),
                "Licensed master plumber handling concealed leaks, CPVC pipelines, bathroom fittings, and pressure pump issues across Indiranagar, Koramangala, and Whitefield.",
                List.of("Leak Fixing", "Pipe Fitting", "Bathroom Repair", "Motor & Tank"), true, 5, 4.9, 12);

        WorkerProfile suresh = createWorker("Suresh Reddy", "suresh@demo.in", "9849223344", "Hyderabad",
                "Electrician", 7, new BigDecimal("280"),
                "Certified domestic electrician specializing in MCB panels, inverter wiring, ceiling fans, EV home charger points, and short-circuit diagnostics.",
                List.of("Wiring", "MCB & Inverter", "Fan & Lights", "Short Circuit"), true, 6, 4.8, 9);

        WorkerProfile deepak = createWorker("Deepak Yadav", "deepak@demo.in", "9811334455", "Delhi NCR",
                "House Painter", 8, new BigDecimal("140"),
                "Experienced interior & exterior painting specialist offering Asian Paints royal finish, waterproof putty, texture walls, and wood polish.",
                List.of("Interior Painting", "Wall Putty", "Waterproofing", "Texture Wall"), true, 4, 4.7, 7);

        WorkerProfile imran = createWorker("Imran Khan", "imran@demo.in", "9820556677", "Mumbai",
                "AC Technician", 10, new BigDecimal("420"),
                "Split, inverter & window AC service expert. Foam-jet deep cleaning, R32/R410 gas charging, copper piping, and PCB repair with 30-day service warranty.",
                List.of("Foam Jet Service", "Gas Refill", "AC Installation", "PCB Repair"), true, 10, 4.9, 18);

        WorkerProfile karthik = createWorker("Karthik Gowda", "karthik@demo.in", "9900445566", "Bengaluru",
                "Vehicle Mechanic", 6, new BigDecimal("320"),
                "Doorstep bike & car breakdown technician covering periodic oil service, brake pads, battery jumpstart, clutch adjustment, and OBD checks.",
                List.of("Bike Service", "Car Diagnostics", "Battery Jumpstart", "Brake Work"), true, 5, 4.6, 8);

        WorkerProfile mahesh = createWorker("Mahesh Patel", "mahesh@demo.in", "9725112299", "Pune",
                "Construction Worker", 12, new BigDecimal("120"),
                "Skilled mason & renovation contractor team for bathroom tile replacement, plastering, brick partition walls, and terrace waterproofing.",
                List.of("Masonry", "Tile Laying", "Plastering", "Renovation"), true, 3, 4.5, 5);

        WorkerProfile sunita = createWorker("Sunita Devi", "sunita@demo.in", "9831667788", "Hyderabad",
                "House Cleaning", 5, new BigDecimal("220"),
                "Eco-friendly home deep cleaning specialist for kitchens, washrooms, balconies, chimney degreasing, and sofa sanitization.",
                List.of("Deep Cleaning", "Kitchen Degreasing", "Bathroom Sanitize", "Sofa Clean"), true, 7, 4.9, 11);

        WorkerProfile rajesh = createWorker("Rajesh Verma", "rajesh@demo.in", "9840998877", "Chennai",
                "Driver", 11, new BigDecimal("200"),
                "Polite, punctual chauffeur experienced with automatic & manual SUVs, airport transfers, family city trips, and highway outstation drives.",
                List.of("Automatic & Manual", "Airport Drops", "Outstation", "Highway Safe"), true, 8, 4.8, 14);

        WorkerProfile gopal = createWorker("Gopal Mali", "gopal@demo.in", "9829001122", "Pune",
                "Gardener", 9, new BigDecimal("150"),
                "Dedicated terrace & lawn gardener offering pruning, organic manure prep, seasonal flowering plants, drip irrigation setup, and monthly upkeep.",
                List.of("Lawn Mowing", "Terrace Garden", "Pruning", "Drip Setup"), true, 4, 4.7, 6);

        createWorker("Vikram Joshi", "vikram@demo.in", "9880776655", "Bengaluru",
                "Computer Technician", 7, new BigDecimal("350"),
                "Hardware & software specialist for Windows/macOS crashes, SSD/RAM upgrades, printer setup, home mesh Wi-Fi, and data backup.",
                List.of("OS Repair", "SSD Upgrade", "Wi-Fi Setup", "Data Backup"), false, 2, 4.8, 4);

        createWorker("Harish Kumar", "harish@demo.in", "9848554433", "Hyderabad",
                "Carpenter", 10, new BigDecimal("300"),
                "Precision carpentry for modular kitchen soft-close hinges, main door locks, bed assembly, sliding wardrobes, and custom shelving.",
                List.of("Wardrobe Fix", "Door Locks", "Modular Kitchen", "Furniture Assembly"), true, 5, 4.8, 9);

        createWorker("Lakshmi Narayana", "lakshmi@demo.in", "9866123987", "Chennai",
                "Cook", 8, new BigDecimal("210"),
                "Hygienic home-style South & North Indian cooking, tiffin meal prep, diabetic-friendly dishes, and weekend family lunch menus.",
                List.of("South Indian", "North Indian", "Healthy Prep", "Family Events"), true, 3, 4.9, 5);

        // Award sample 5-job and 10-job milestone incentives so worker dashboards shine immediately
        awardSeedIncentive(ramesh, 1, 5, "KC-SEED101");
        awardSeedIncentive(imran, 1, 5, "KC-SEED201");
        awardSeedIncentive(imran, 2, 10, "KC-SEED202");
        awardSeedIncentive(suresh, 1, 5, "KC-SEED301");
        awardSeedIncentive(sunita, 1, 5, "KC-SEED401");
        awardSeedIncentive(karthik, 1, 5, "KC-SEED501");
        awardSeedIncentive(rajesh, 1, 5, "KC-SEED601");
        awardSeedIncentive(gopal, 1, 5, "KC-SEED701");

        // Seed one completed encrypted booking + review for Priya → Ramesh (so Priya is a returning customer; Arjun still gets 30% OFF!)
        Booking completed = createEncryptedSeedBooking(
                "KC-DEMO8421", priya, ramesh,
                LocalDate.now().minusDays(4), LocalTime.of(10, 30), 2,
                "Flat 402, Silver Oak Residency, 100 Feet Road, Indiranagar, Bengaluru 560038",
                "Kitchen sink trap leaking continuously and bathroom mixer valve is loose.",
                BookingStatus.COMPLETED, true, PaymentStatus.PAID, PaymentMethod.UPI
        );
        reviewRepository.save(new Review(completed, priya, ramesh, 5,
                "Arrived right on time, fixed the concealed leak cleanly without breaking tiles, and charged the exact agreed rate. Highly recommended!"));

        // Seed one active upcoming encrypted booking for Priya → Suresh
        createEncryptedSeedBooking(
                "KC-DEMO9530", priya, suresh,
                LocalDate.now().plusDays(1), LocalTime.of(15, 0), 2,
                "Flat 402, Silver Oak Residency, 100 Feet Road, Indiranagar, Bengaluru 560038",
                "Install two BLDC ceiling fans and replace a 16A geyser switchboard.",
                BookingStatus.CONFIRMED, false, PaymentStatus.PENDING, PaymentMethod.CASH_ON_COMPLETION
        );

        // Seed one pending encrypted request for Ramesh
        createEncryptedSeedBooking(
                "KC-DEMO9912", priya, ramesh,
                LocalDate.now().plusDays(3), LocalTime.of(11, 0), 1,
                "Flat 402, Silver Oak Residency, 100 Feet Road, Indiranagar, Bengaluru 560038",
                "Annual overhead water tank valve inspection and tap washer replacement.",
                BookingStatus.PENDING, false, PaymentStatus.PENDING, PaymentMethod.UPI
        );

        // Keep worker counters accurate
        ramesh.setCompletedJobsCount(5);
        workerRepository.save(ramesh);
    }

    private WorkerProfile createWorker(String name, String email, String phone, String city,
                                       String categoryName, int exp, BigDecimal price, String description,
                                       List<String> skills, boolean verified, int completedJobs,
                                       double avgRating, int reviewCount) {
        User user = userRepository.save(new User(name, email, phone,
                passwordEncoder.encode("Worker@123"), Role.WORKER, city));
        ServiceCategory cat = categoryRepository.findByCategoryNameIgnoreCase(categoryName).orElseThrow();
        WorkerProfile wp = new WorkerProfile();
        wp.setUser(user);
        wp.setCategory(cat);
        wp.setExperience(exp);
        wp.setPrice(price);
        wp.setBillingNote(cat.getBillingMethod());
        wp.setLocation(city);
        wp.setDescription(description);
        wp.setProfileImage("/images/default-avatar.svg");
        wp.setVerified(verified);
        wp.setAvailable(true);
        wp.setCompletedJobsCount(completedJobs);
        wp.setAvgRating(avgRating);
        wp.setReviewCount(reviewCount);
        wp.replaceSkills(skills);
        return workerRepository.save(wp);
    }

    private void awardSeedIncentive(WorkerProfile wp, int milestone, int jobs, String code) {
        BigDecimal bonus = new BigDecimal("500.00");
        incentiveRepository.save(new WorkerIncentive(wp, milestone, jobs, bonus, code));
        wp.setTotalIncentivesEarned(wp.getTotalIncentivesEarned().add(bonus));
        workerRepository.save(wp);
    }

    private Booking createEncryptedSeedBooking(String code, User customer, WorkerProfile worker,
                                               LocalDate date, LocalTime time, int hours,
                                               String address, String description,
                                               BookingStatus status, boolean firstDiscount,
                                               PaymentStatus paymentStatus, PaymentMethod method) {
        BigDecimal subtotal = worker.getPrice().multiply(BigDecimal.valueOf(hours));
        BigDecimal discount = firstDiscount ? subtotal.multiply(new BigDecimal("0.30")) : BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount);

        EncryptedPayload encAddr = cryptoService.encrypt(code, customer.getId(), worker.getUser().getId(), "service_address", address);
        EncryptedPayload encDesc = cryptoService.encrypt(code, customer.getId(), worker.getUser().getId(), "work_description", description);

        Booking b = new Booking();
        b.setBookingCode(code);
        b.setCustomer(customer);
        b.setWorker(worker);
        b.setServiceDate(date);
        b.setServiceTime(time);
        b.setEstimatedHours(hours);
        b.setServiceAddress(encAddr.envelope());
        b.setWorkDescription(encDesc.envelope());
        b.setHourlyRate(worker.getPrice());
        b.setSubtotalAmount(subtotal);
        b.setDiscountAmount(discount);
        b.setFirstUserDiscountApplied(firstDiscount);
        b.setTotalAmount(total);
        b.setWorkerPayout(subtotal);
        b.setStatus(status);
        b.setEncrypted(true);
        b.setEncryptionKeyVersion(encAddr.keyVersion());
        b.setEncryptionFingerprint(encAddr.fingerprint());
        b = bookingRepository.save(b);

        Payment p = new Payment(b, total, method, paymentStatus, "KC-TXN-" + code.substring(3));
        if (paymentStatus == PaymentStatus.PAID) {
            p.setPaidAt(LocalDateTime.now().minusDays(4));
        }
        paymentRepository.save(p);

        EncryptedPayload msg = cryptoService.encrypt(code, customer.getId(), worker.getUser().getId(), "message",
                "End-to-end encrypted channel active (" + b.getEncryptionFingerprint() + "). Address & details are protected with AES-256-GCM.");
        messageRepository.save(new BookingMessage(b, customer, msg.envelope(), msg.ivBase64(), msg.keyVersion()));
        return b;
    }
}
