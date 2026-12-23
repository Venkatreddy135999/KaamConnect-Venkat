package com.kaamconnect.service;

import com.kaamconnect.dto.PriceEstimateDto;
import com.kaamconnect.entity.BookingStatus;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Computes transparent, reasonable labour estimates, enforces minimum booking slabs
 * (e.g. 2-hour slab for on-demand drivers), and applies the automatic 30% first-time
 * customer discount while protecting full worker payout.
 */
@Service
public class PricingService {

    private static final List<BookingStatus> NON_QUALIFYING_STATUSES =
            List.of(BookingStatus.CANCELLED, BookingStatus.REJECTED);

    private final BookingRepository bookingRepository;
    private final int firstUserDiscountPercent;

    public PricingService(BookingRepository bookingRepository,
                          @Value("${kaamconnect.pricing.first-user-discount-percent:30}") int firstUserDiscountPercent) {
        this.bookingRepository = bookingRepository;
        this.firstUserDiscountPercent = firstUserDiscountPercent;
    }

    @Transactional(readOnly = true)
    public boolean isEligibleForFirstUserOffer(Long customerId) {
        if (customerId == null) {
            return false;
        }
        return bookingRepository.countByCustomerIdAndStatusNotIn(customerId, NON_QUALIFYING_STATUSES) == 0;
    }

    @Transactional(readOnly = true)
    public PriceEstimateDto calculateEstimate(Long customerId, WorkerProfile worker, int requestedHours) {
        int minHours = Math.max(1, worker.getCategory().getMinBookingHours());
        int billableHours = Math.max(minHours, requestedHours);
        BigDecimal rate = worker.getPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = rate.multiply(BigDecimal.valueOf(billableHours)).setScale(2, RoundingMode.HALF_UP);

        boolean eligible = isEligibleForFirstUserOffer(customerId);
        BigDecimal discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (eligible && firstUserDiscountPercent > 0) {
            discountAmount = subtotal
                    .multiply(BigDecimal.valueOf(firstUserDiscountPercent))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        BigDecimal total = subtotal.subtract(discountAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        // Platform funds the welcome offer so workers always receive their full fair rate.
        BigDecimal workerPayout = subtotal;

        String note = worker.getBillingNote() != null && !worker.getBillingNote().isBlank()
                ? worker.getBillingNote()
                : worker.getCategory().getBillingMethod();

        return new PriceEstimateDto(
                rate,
                billableHours,
                minHours,
                subtotal,
                eligible,
                eligible ? firstUserDiscountPercent : 0,
                discountAmount,
                total,
                workerPayout,
                note
        );
    }

    public int getFirstUserDiscountPercent() {
        return firstUserDiscountPercent;
    }
}
