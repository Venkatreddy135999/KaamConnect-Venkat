package com.kaamconnect.dto;

import java.math.BigDecimal;

public record PriceEstimateDto(
        BigDecimal hourlyRate,
        int billableHours,
        int minimumHours,
        BigDecimal subtotal,
        boolean firstUserDiscountEligible,
        int discountPercent,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        BigDecimal workerPayout,
        String billingNote
) {}
