package com.kaamconnect.controller;

import com.kaamconnect.dto.ReviewRequest;
import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public String submit(@AuthenticationPrincipal CustomUserDetails user,
                         @Valid @ModelAttribute("reviewRequest") ReviewRequest req,
                         BindingResult result,
                         RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("errorMessage", "Please select a valid star rating (1–5).");
            return "redirect:/bookings/" + req.getBookingId();
        }
        reviewService.submitReview(user.getId(), req);
        ra.addFlashAttribute("successMessage", "Thank you! Your review has been published.");
        return "redirect:/bookings/" + req.getBookingId();
    }
}
