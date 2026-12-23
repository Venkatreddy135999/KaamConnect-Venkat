package com.kaamconnect.controller;

import com.kaamconnect.dto.BookingViewDto;
import com.kaamconnect.dto.ProfileUpdateRequest;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.User;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class CustomerController {

    private final WorkerService workerService;
    private final CategoryService categoryService;
    private final BookingService bookingService;
    private final CustomerService customerService;
    private final ReviewService reviewService;
    private final PricingService pricingService;

    public CustomerController(WorkerService workerService,
                              CategoryService categoryService,
                              BookingService bookingService,
                              CustomerService customerService,
                              ReviewService reviewService,
                              PricingService pricingService) {
        this.workerService = workerService;
        this.categoryService = categoryService;
        this.bookingService = bookingService;
        this.customerService = customerService;
        this.reviewService = reviewService;
        this.pricingService = pricingService;
    }

    @GetMapping("/workers")
    public String publicSearch(@RequestParam(required = false) Long categoryId,
                               @RequestParam(required = false) String keyword,
                               @RequestParam(required = false) String location,
                               @RequestParam(required = false) BigDecimal minPrice,
                               @RequestParam(required = false) BigDecimal maxPrice,
                               @RequestParam(required = false) Double minRating,
                               @RequestParam(required = false) Integer minExp,
                               @RequestParam(defaultValue = "false") boolean onlyAvailable,
                               @RequestParam(defaultValue = "rating") String sort,
                               @RequestParam(defaultValue = "0") int page,
                               @AuthenticationPrincipal CustomUserDetails currentUser,
                               Model model) {
        Page<WorkerProfile> workers = workerService.search(
                categoryId, keyword, location, minPrice, maxPrice, minRating, minExp, onlyAvailable, sort, page, 9);
        model.addAttribute("workers", workers);
        model.addAttribute("categories", categoryService.getAll());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("location", location);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("minRating", minRating);
        model.addAttribute("minExp", minExp);
        model.addAttribute("onlyAvailable", onlyAvailable);
        model.addAttribute("sort", sort);
        if (currentUser != null) {
            model.addAttribute("firstUserEligible", pricingService.isEligibleForFirstUserOffer(currentUser.getId()));
        }
        return "customer/search-workers";
    }

    @GetMapping("/customer/search")
    public String customerSearchRedirect() {
        return "redirect:/workers";
    }

    @GetMapping("/workers/{id}")
    public String workerDetails(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails currentUser,
                                Model model) {
        WorkerProfile worker = workerService.getById(id);
        model.addAttribute("worker", worker);
        model.addAttribute("reviews", reviewService.getForWorker(id));
        model.addAttribute("slots", workerService.getUpcomingAvailability(id));
        if (currentUser != null) {
            model.addAttribute("firstUserEligible", pricingService.isEligibleForFirstUserOffer(currentUser.getId()));
        }
        return "customer/worker-details";
    }

    @GetMapping("/customer/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        List<BookingViewDto> all = bookingService.getCustomerBookings(user.getId());
        long upcoming = all.stream().filter(b ->
                b.status() == BookingStatus.PENDING || b.status() == BookingStatus.CONFIRMED || b.status() == BookingStatus.IN_PROGRESS).count();
        long completed = all.stream().filter(b -> b.status() == BookingStatus.COMPLETED).count();
        long cancelled = all.stream().filter(b -> b.status() == BookingStatus.CANCELLED || b.status() == BookingStatus.REJECTED).count();

        model.addAttribute("bookings", all);
        model.addAttribute("upcomingCount", upcoming);
        model.addAttribute("completedCount", completed);
        model.addAttribute("cancelledCount", cancelled);
        model.addAttribute("reviews", reviewService.getForCustomer(user.getId()));
        model.addAttribute("firstUserEligible", pricingService.isEligibleForFirstUserOffer(user.getId()));
        return "customer/customer-dashboard";
    }

    @GetMapping("/customer/bookings")
    public String myBookings(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("bookings", bookingService.getCustomerBookings(user.getId()));
        return "customer/my-bookings";
    }

    @GetMapping("/customer/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        User entity = customerService.getById(user.getId());
        ProfileUpdateRequest form = new ProfileUpdateRequest();
        form.setFullName(entity.getFullName());
        form.setPhone(entity.getPhone());
        form.setCity(entity.getCity());
        model.addAttribute("profileForm", form);
        model.addAttribute("userEntity", entity);
        model.addAttribute("firstUserEligible", pricingService.isEligibleForFirstUserOffer(user.getId()));
        return "customer/customer-profile";
    }

    @PostMapping("/customer/profile")
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails user,
                                @Valid @ModelAttribute("profileForm") ProfileUpdateRequest form,
                                BindingResult result,
                                Model model,
                                RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("userEntity", customerService.getById(user.getId()));
            return "customer/customer-profile";
        }
        customerService.updateProfile(user.getId(), form);
        ra.addFlashAttribute("successMessage", "Profile updated successfully.");
        return "redirect:/customer/profile";
    }
}
