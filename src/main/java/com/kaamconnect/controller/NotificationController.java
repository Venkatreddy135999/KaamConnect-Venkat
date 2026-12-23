package com.kaamconnect.controller;

import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("notifications", notificationService.getRecent(user.getId()));
        return "notifications";
    }

    @PostMapping("/read-all")
    public String readAll(@AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markAllRead(user.getId());
        return "redirect:/notifications";
    }

    @PostMapping("/{id}/read")
    public String readOne(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markRead(id, user.getId());
        return "redirect:/notifications";
    }
}
