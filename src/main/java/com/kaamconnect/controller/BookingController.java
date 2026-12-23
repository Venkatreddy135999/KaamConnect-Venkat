package com.kaamconnect.controller;

import com.kaamconnect.dto.*;
import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.PaymentMethod;
import com.kaamconnect.entity.Role;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.BookingService;
import com.kaamconnect.service.ComplaintService;
import com.kaamconnect.service.PricingService;
import com.kaamconnect.service.WorkerService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final WorkerService workerService;
    private final PricingService pricingService;
    private final ComplaintService complaintService;

    public BookingController(BookingService bookingService,
                             WorkerService workerService,
                             PricingService pricingService,
                             ComplaintService complaintService) {
        this.bookingService = bookingService;
        this.workerService = workerService;
        this.pricingService = pricingService;
        this.complaintService = complaintService;
    }

    @GetMapping("/new/{workerId}")
    public String bookingForm(@PathVariable Long workerId,
                              @AuthenticationPrincipal CustomUserDetails user,
                              Model model,
                              RedirectAttributes ra) {
        if (user.getRole() != Role.CUSTOMER) {
            ra.addFlashAttribute("errorMessage", "Please log in with a customer account to book a worker.");
            return "redirect:/workers/" + workerId;
        }
        WorkerProfile worker = workerService.getById(workerId);
        int defaultHours = Math.max(2, worker.getCategory().getMinBookingHours());

        BookingRequest form = new BookingRequest();
        form.setWorkerId(worker.getId());
        form.setServiceDate(LocalDate.now().plusDays(1));
        form.setServiceTime(LocalTime.of(10, 0));
        form.setEstimatedHours(defaultHours);
        form.setPaymentMethod(PaymentMethod.UPI);

        PriceEstimateDto estimate = pricingService.calculateEstimate(user.getId(), worker, defaultHours);

        model.addAttribute("worker", worker);
        model.addAttribute("bookingRequest", form);
        model.addAttribute("estimate", estimate);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "customer/booking-form";
    }

    @GetMapping("/api/estimate")
    @ResponseBody
    public PriceEstimateDto estimate(@RequestParam Long workerId,
                                     @RequestParam int hours,
                                     @AuthenticationPrincipal CustomUserDetails user) {
        WorkerProfile worker = workerService.getById(workerId);
        return pricingService.calculateEstimate(user.getId(), worker, Math.max(1, Math.min(12, hours)));
    }

    @PostMapping
    public String createBooking(@AuthenticationPrincipal CustomUserDetails user,
                                @Valid @ModelAttribute("bookingRequest") BookingRequest req,
                                BindingResult result,
                                Model model,
                                RedirectAttributes ra) {
        WorkerProfile worker = workerService.getById(req.getWorkerId());
        if (result.hasErrors()) {
            model.addAttribute("worker", worker);
            model.addAttribute("estimate", pricingService.calculateEstimate(user.getId(), worker, req.getEstimatedHours()));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "customer/booking-form";
        }
        try {
            Booking created = bookingService.createBooking(user.getId(), req);
            ra.addFlashAttribute("successMessage",
                    "Booking " + created.getBookingCode() + " confirmed and protected with AES-256-GCM E2EE!");
            return "redirect:/bookings/" + created.getId();
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("worker", worker);
            model.addAttribute("estimate", pricingService.calculateEstimate(user.getId(), worker, req.getEstimatedHours()));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "customer/booking-form";
        }
    }

    @GetMapping("/{id}")
    public String bookingDetail(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails user,
                                Model model) {
        BookingViewDto booking = bookingService.getAuthorizedBookingView(id, user.getId(), user.getRole());
        model.addAttribute("booking", booking);
        model.addAttribute("messages", bookingService.getMessages(id, user.getId(), user.getRole()));
        ReviewRequest reviewForm = new ReviewRequest();
        reviewForm.setBookingId(id);
        model.addAttribute("reviewRequest", reviewForm);
        ComplaintRequest complaintForm = new ComplaintRequest();
        complaintForm.setBookingId(id);
        model.addAttribute("complaintRequest", complaintForm);
        return "customer/booking-detail";
    }

    @PostMapping("/{id}/messages")
    public String sendMessage(@PathVariable Long id,
                              @AuthenticationPrincipal CustomUserDetails user,
                              @RequestParam String content,
                              RedirectAttributes ra) {
        bookingService.sendEncryptedMessage(id, user.getId(), user.getRole(), content);
        ra.addFlashAttribute("successMessage", "Encrypted message sent.");
        return "redirect:/bookings/" + id;
    }

    @PostMapping("/{id}/accept")
    public String accept(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user, RedirectAttributes ra) {
        bookingService.acceptBooking(id, user.getId());
        ra.addFlashAttribute("successMessage", "Booking accepted and confirmed!");
        return "redirect:/bookings/" + id;
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails user,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes ra) {
        bookingService.rejectBooking(id, user.getId(), reason);
        ra.addFlashAttribute("successMessage", "Booking declined.");
        return "redirect:/worker/requests";
    }

    @PostMapping("/{id}/start")
    public String start(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user, RedirectAttributes ra) {
        bookingService.startWork(id, user.getId());
        ra.addFlashAttribute("successMessage", "Job marked In Progress.");
        return "redirect:/bookings/" + id;
    }

    @PostMapping("/{id}/complete")
    public String complete(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user, RedirectAttributes ra) {
        bookingService.confirmCompletion(id, user.getId(), user.getRole());
        ra.addFlashAttribute("successMessage", "Job marked Completed! Worker payout & milestone check processed.");
        return "redirect:/bookings/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails user,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes ra) {
        bookingService.cancelBooking(id, user.getId(), user.getRole(), reason);
        ra.addFlashAttribute("successMessage", "Booking cancelled.");
        return "redirect:/bookings/" + id;
    }

    @PostMapping("/{id}/complaints")
    public String fileComplaint(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails user,
                                @Valid @ModelAttribute("complaintRequest") ComplaintRequest req,
                                BindingResult result,
                                RedirectAttributes ra) {
        req.setBookingId(id);
        if (result.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Please describe the complaint in at least 10 characters.");
            return "redirect:/bookings/" + id;
        }
        complaintService.fileComplaint(user.getId(), req);
        ra.addFlashAttribute("successMessage", "Complaint submitted. Our admin team will review it shortly.");
        return "redirect:/bookings/" + id;
    }
}
