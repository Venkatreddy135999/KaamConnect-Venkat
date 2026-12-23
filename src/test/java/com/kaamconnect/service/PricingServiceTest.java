package com.kaamconnect.service;

import com.kaamconnect.dto.PriceEstimateDto;
import com.kaamconnect.entity.ServiceCategory;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Test
    void firstTimeCustomerGets30PercentDiscountWhileWorkerGetsFullPayout() {
        PricingService service = new PricingService(bookingRepository, 30);
        when(bookingRepository.countByCustomerIdAndStatusNotIn(eq(1L), anyList())).thenReturn(0L);

        ServiceCategory plumber = new ServiceCategory("Plumber", "Pipe repairs", "bi-droplet",
                new BigDecimal("200"), new BigDecimal("400"), "Per visit", 1);
        WorkerProfile worker = new WorkerProfile();
        worker.setCategory(plumber);
        worker.setPrice(new BigDecimal("300"));

        PriceEstimateDto est = service.calculateEstimate(1L, worker, 2);

        assertTrue(est.firstUserDiscountEligible());
        assertEquals(new BigDecimal("600.00"), est.subtotal());
        assertEquals(new BigDecimal("180.00"), est.discountAmount());
        assertEquals(new BigDecimal("420.00"), est.totalAmount());
        assertEquals(new BigDecimal("600.00"), est.workerPayout());
    }

    @Test
    void returningCustomerPaysFullPriceAndDriverEnforcesTwoHourSlab() {
        PricingService service = new PricingService(bookingRepository, 30);
        when(bookingRepository.countByCustomerIdAndStatusNotIn(eq(2L), anyList())).thenReturn(1L);

        ServiceCategory driver = new ServiceCategory("Driver", "On-demand", "bi-car-front",
                new BigDecimal("150"), new BigDecimal("250"), "Min 2-4 hr slab", 2);
        WorkerProfile worker = new WorkerProfile();
        worker.setCategory(driver);
        worker.setPrice(new BigDecimal("200"));

        PriceEstimateDto est = service.calculateEstimate(2L, worker, 1);

        assertFalse(est.firstUserDiscountEligible());
        assertEquals(2, est.billableHours());
        assertEquals(new BigDecimal("400.00"), est.totalAmount());
        assertEquals(new BigDecimal("0.00"), est.discountAmount());
    }
}
