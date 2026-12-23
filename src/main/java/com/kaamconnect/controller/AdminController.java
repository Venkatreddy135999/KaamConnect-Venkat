package com.kaamconnect.controller;

import com.kaamconnect.dto.CategoryRequest;
import com.kaamconnect.dto.DashboardStatsDto;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.ComplaintStatus;
import com.kaamconnect.entity.Role;
import com.kaamconnect.repository.BookingRepository;
import com.kaamconnect.repository.ComplaintRepository;
import com.kaamconnect.repository.PaymentRepository;
import com.kaamconnect.repository.UserRepository;
import com.kaamconnect.repository.WorkerRepository;
import com.kaamconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final WorkerRepository workerRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final ComplaintRepository complaintRepository;
    private final WorkerService workerService;
    private final CategoryService categoryService;
    private final PaymentService paymentService;
    private final ComplaintService complaintService;
    private final ReviewService reviewService;
    private final BookingService bookingService;

    public AdminController(UserRepository userRepository,
                           WorkerRepository workerRepository,
                           BookingRepository bookingRepository,
                           PaymentRepository paymentRepository,
                           ComplaintRepository complaintRepository,
                           WorkerService workerService,
                           CategoryService categoryService,
                           PaymentService paymentService,
                           ComplaintService complaintService,
                           ReviewService reviewService,
                           BookingService bookingService) {
        this.userRepository = userRepository;
        this.workerRepository = workerRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.complaintRepository = complaintRepository;
        this.workerService = workerService;
        this.categoryService = categoryService;
        this.paymentService = paymentService;
        this.complaintService = complaintService;
        this.reviewService = reviewService;
        this.bookingService = bookingService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        DashboardStatsDto stats = new DashboardStatsDto(
                userRepository.countByRole(Role.CUSTOMER),
                userRepository.countByRole(Role.WORKER),
                bookingRepository.count(),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                workerRepository.countByVerifiedFalse(),
                complaintRepository.countByStatus(ComplaintStatus.OPEN),
                paymentService.totalPaid(),
                paymentService.totalPending()
        );
        model.addAttribute("stats", stats);
        model.addAttribute("recentBookings", bookingRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 8)).getContent());
        model.addAttribute("pendingWorkers", workerRepository.findAllByOrderByVerifiedAscIdDesc().stream().filter(w -> !w.isVerified()).toList());
        return "admin/admin-dashboard";
    }

    @GetMapping("/users")
    public String manageUsers(Model model) {
        model.addAttribute("customers", userRepository.findByRoleOrderByCreatedAtDesc(Role.CUSTOMER));
        model.addAttribute("reviews", reviewService.getAll());
        return "admin/manage-users";
    }

    @PostMapping("/users/{id}/toggle-active")
    public String toggleUserActive(@PathVariable Long id, RedirectAttributes ra) {
        userRepository.findById(id).ifPresent(u -> {
            if (u.getRole() != Role.ADMIN) {
                u.setActive(!u.isActive());
                userRepository.save(u);
                ra.addFlashAttribute("successMessage",
                        (u.isActive() ? "Unblocked " : "Blocked ") + u.getFullName() + ".");
            }
        });
        return "redirect:/admin/users";
    }

    @PostMapping("/reviews/{id}/delete")
    public String deleteReview(@PathVariable Long id, RedirectAttributes ra) {
        reviewService.deleteReview(id);
        ra.addFlashAttribute("successMessage", "Review removed and worker rating recalculated.");
        return "redirect:/admin/users";
    }

    @GetMapping("/workers")
    public String manageWorkers(Model model) {
        model.addAttribute("workers", workerService.getAllForAdmin());
        return "admin/manage-workers";
    }

    @PostMapping("/workers/{id}/verify")
    public String verifyWorker(@PathVariable Long id, @RequestParam boolean verified, RedirectAttributes ra) {
        workerService.setVerified(id, verified);
        ra.addFlashAttribute("successMessage", verified ? "Worker verified!" : "Worker verification removed.");
        return "redirect:/admin/workers";
    }

    @GetMapping("/categories")
    public String manageCategories(Model model) {
        model.addAttribute("categories", categoryService.getAll());
        model.addAttribute("categoryForm", new CategoryRequest());
        return "admin/manage-categories";
    }

    @PostMapping("/categories")
    public String saveCategory(@Valid @ModelAttribute("categoryForm") CategoryRequest form,
                               BindingResult result,
                               Model model,
                               RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAll());
            return "admin/manage-categories";
        }
        if (form.getId() != null) {
            categoryService.update(form.getId(), form);
            ra.addFlashAttribute("successMessage", "Category updated.");
        } else {
            categoryService.create(form);
            ra.addFlashAttribute("successMessage", "Category added.");
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes ra) {
        categoryService.delete(id);
        ra.addFlashAttribute("successMessage", "Category deleted.");
        return "redirect:/admin/categories";
    }

    @GetMapping("/bookings")
    public String manageBookings(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("bookings", bookingRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), 15)));
        model.addAttribute("payments", paymentRepository.findAllByOrderByIdDesc());
        return "admin/manage-bookings";
    }

    @PostMapping("/bookings/{id}/complete")
    public String adminCompleteBooking(@PathVariable Long id, RedirectAttributes ra) {
        bookingService.confirmCompletion(id, null, Role.ADMIN);
        ra.addFlashAttribute("successMessage", "Booking marked completed.");
        return "redirect:/admin/bookings";
    }

    @GetMapping("/complaints")
    public String manageComplaints(Model model) {
        model.addAttribute("complaints", complaintService.getAll());
        model.addAttribute("statuses", ComplaintStatus.values());
        return "admin/manage-complaints";
    }

    @PostMapping("/complaints/{id}")
    public String updateComplaint(@PathVariable Long id,
                                  @RequestParam ComplaintStatus status,
                                  @RequestParam(required = false) String adminNote,
                                  RedirectAttributes ra) {
        complaintService.updateStatus(id, status, adminNote);
        ra.addFlashAttribute("successMessage", "Complaint status updated.");
        return "redirect:/admin/complaints";
    }
}
