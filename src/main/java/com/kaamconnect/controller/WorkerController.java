package com.kaamconnect.controller;

import com.kaamconnect.dto.AvailabilityRequest;
import com.kaamconnect.dto.BookingViewDto;
import com.kaamconnect.dto.WorkerProfileRequest;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.WorkerIncentive;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.BookingService;
import com.kaamconnect.service.CategoryService;
import com.kaamconnect.service.ReviewService;
import com.kaamconnect.service.WorkerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/worker")
public class WorkerController {

    private final WorkerService workerService;
    private final BookingService bookingService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;

    @Value("${kaamconnect.incentive.every-n-jobs:5}")
    private int incentiveEvery;

    public WorkerController(WorkerService workerService,
                            BookingService bookingService,
                            CategoryService categoryService,
                            ReviewService reviewService) {
        this.workerService = workerService;
        this.bookingService = bookingService;
        this.categoryService = categoryService;
        this.reviewService = reviewService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        WorkerProfile worker = workerService.getByUserId(user.getId());
        List<BookingViewDto> bookings = bookingService.getWorkerBookings(worker.getId());

        long pendingCount = bookings.stream().filter(b -> b.status() == BookingStatus.PENDING).count();
        long activeCount = bookings.stream().filter(b ->
                b.status() == BookingStatus.CONFIRMED || b.status() == BookingStatus.IN_PROGRESS).count();
        BigDecimal jobEarnings = bookings.stream()
                .filter(b -> b.status() == BookingStatus.COMPLETED)
                .map(BookingViewDto::workerPayout)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int jobsInCycle = worker.getCompletedJobsCount() % incentiveEvery;
        int jobsToNextBonus = jobsInCycle == 0 && worker.getCompletedJobsCount() > 0
                ? incentiveEvery : incentiveEvery - jobsInCycle;

        model.addAttribute("worker", worker);
        model.addAttribute("bookings", bookings);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("jobEarnings", jobEarnings);
        model.addAttribute("totalEarnings", jobEarnings.add(worker.getTotalIncentivesEarned()));
        model.addAttribute("jobsInCycle", jobsInCycle);
        model.addAttribute("jobsToNextBonus", jobsToNextBonus);
        model.addAttribute("progressPercent", (jobsInCycle * 100) / incentiveEvery);
        model.addAttribute("incentives", workerService.getIncentives(worker.getId()));
        return "worker/worker-dashboard";
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        WorkerProfile worker = workerService.getByUserId(user.getId());
        WorkerProfileRequest form = new WorkerProfileRequest();
        form.setCategoryId(worker.getCategory().getId());
        form.setDescription(worker.getDescription());
        form.setExperience(worker.getExperience());
        form.setPrice(worker.getPrice());
        form.setBillingNote(worker.getBillingNote());
        form.setLocation(worker.getLocation());
        form.setAvailable(worker.isAvailable());
        form.setSkillsCsv(worker.getSkills().stream().map(s -> s.getSkillName()).collect(Collectors.joining(", ")));

        model.addAttribute("worker", worker);
        model.addAttribute("profileForm", form);
        model.addAttribute("availabilityForm", new AvailabilityRequest());
        model.addAttribute("slots", workerService.getUpcomingAvailability(worker.getId()));
        model.addAttribute("categories", categoryService.getAll());
        return "worker/worker-profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@AuthenticationPrincipal CustomUserDetails user,
                              @Valid @ModelAttribute("profileForm") WorkerProfileRequest form,
                              BindingResult result,
                              @RequestParam(value = "photo", required = false) MultipartFile photo,
                              Model model,
                              RedirectAttributes ra) {
        if (result.hasErrors()) {
            WorkerProfile worker = workerService.getByUserId(user.getId());
            model.addAttribute("worker", worker);
            model.addAttribute("availabilityForm", new AvailabilityRequest());
            model.addAttribute("slots", workerService.getUpcomingAvailability(worker.getId()));
            model.addAttribute("categories", categoryService.getAll());
            return "worker/worker-profile";
        }
        workerService.updateProfile(user.getId(), form, photo);
        ra.addFlashAttribute("successMessage", "Worker profile saved successfully!");
        return "redirect:/worker/profile";
    }

    @PostMapping("/availability/toggle")
    public String toggleAvailability(@AuthenticationPrincipal CustomUserDetails user, RedirectAttributes ra) {
        workerService.toggleAvailability(user.getId());
        ra.addFlashAttribute("successMessage", "Availability status updated.");
        return "redirect:/worker/dashboard";
    }

    @PostMapping("/availability/add")
    public String addSlot(@AuthenticationPrincipal CustomUserDetails user,
                          @Valid @ModelAttribute("availabilityForm") AvailabilityRequest req,
                          BindingResult result,
                          RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Please fill in valid date and time range.");
            return "redirect:/worker/profile";
        }
        workerService.addAvailability(user.getId(), req);
        ra.addFlashAttribute("successMessage", "Availability slot added.");
        return "redirect:/worker/profile";
    }

    @PostMapping("/availability/{slotId}/delete")
    public String deleteSlot(@AuthenticationPrincipal CustomUserDetails user,
                             @PathVariable Long slotId,
                             RedirectAttributes ra) {
        workerService.removeAvailability(user.getId(), slotId);
        ra.addFlashAttribute("successMessage", "Slot removed.");
        return "redirect:/worker/profile";
    }

    @GetMapping("/requests")
    public String bookingRequests(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        WorkerProfile worker = workerService.getByUserId(user.getId());
        model.addAttribute("worker", worker);
        model.addAttribute("bookings", bookingService.getWorkerBookings(worker.getId()));
        return "worker/booking-requests";
    }

    @GetMapping("/earnings")
    public String earnings(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        WorkerProfile worker = workerService.getByUserId(user.getId());
        List<BookingViewDto> completed = bookingService.getWorkerBookings(worker.getId()).stream()
                .filter(b -> b.status() == BookingStatus.COMPLETED)
                .toList();
        BigDecimal jobTotal = completed.stream()
                .map(BookingViewDto::workerPayout)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<WorkerIncentive> incentives = workerService.getIncentives(worker.getId());
        int jobsInCycle = worker.getCompletedJobsCount() % incentiveEvery;

        model.addAttribute("worker", worker);
        model.addAttribute("completedBookings", completed);
        model.addAttribute("incentives", incentives);
        model.addAttribute("jobTotal", jobTotal);
        model.addAttribute("grandTotal", jobTotal.add(worker.getTotalIncentivesEarned()));
        model.addAttribute("jobsInCycle", jobsInCycle);
        model.addAttribute("progressPercent", (jobsInCycle * 100) / incentiveEvery);
        return "worker/worker-earnings";
    }

    @GetMapping("/reviews")
    public String reviews(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        WorkerProfile worker = workerService.getByUserId(user.getId());
        model.addAttribute("worker", worker);
        model.addAttribute("reviews", reviewService.getForWorker(worker.getId()));
        return "worker/worker-reviews";
    }
}
