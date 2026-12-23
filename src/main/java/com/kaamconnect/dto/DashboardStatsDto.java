package com.kaamconnect.dto;

import java.math.BigDecimal;

public record DashboardStatsDto(
        long totalCustomers,
        long totalWorkers,
        long totalBookings,
        long completedBookings,
        long pendingVerifications,
        long openComplaints,
        BigDecimal totalPaidRevenue,
        BigDecimal totalPendingPayments
) {}
