package com.kaamconnect.config;

import com.kaamconnect.security.CustomUserDetails;
import com.kaamconnect.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;

@ControllerAdvice
public class GlobalModelAdvice {

    private final NotificationService notificationService;

    @Value("${kaamconnect.pricing.first-user-discount-percent:30}")
    private int firstUserDiscountPercent;

    @Value("${kaamconnect.incentive.every-n-jobs:5}")
    private int incentiveEveryJobs;

    @Value("${kaamconnect.incentive.bonus-amount:500.00}")
    private BigDecimal incentiveBonusAmount;

    public GlobalModelAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute("currentUser")
    public CustomUserDetails currentUser(@AuthenticationPrincipal CustomUserDetails user) {
        return user;
    }

    @ModelAttribute("unreadNotifications")
    public long unreadNotifications(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) {
            return 0L;
        }
        return notificationService.countUnread(user.getId());
    }

    @ModelAttribute("appDiscountPercent")
    public int appDiscountPercent() {
        return firstUserDiscountPercent;
    }

    @ModelAttribute("appIncentiveEvery")
    public int appIncentiveEvery() {
        return incentiveEveryJobs;
    }

    @ModelAttribute("appIncentiveBonus")
    public String appIncentiveBonus() {
        return incentiveBonusAmount.stripTrailingZeros().toPlainString();
    }
}
