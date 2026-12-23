package com.kaamconnect.service;

import com.kaamconnect.dto.ComplaintRequest;
import com.kaamconnect.entity.Booking;
import com.kaamconnect.entity.Complaint;
import com.kaamconnect.entity.ComplaintStatus;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.BookingRepository;
import com.kaamconnect.repository.ComplaintRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final BookingRepository bookingRepository;

    public ComplaintService(ComplaintRepository complaintRepository, BookingRepository bookingRepository) {
        this.complaintRepository = complaintRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public Complaint fileComplaint(Long customerId, ComplaintRequest req) {
        Booking booking = bookingRepository.findById(req.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        if (!booking.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("You can only file complaints for your own bookings.");
        }
        return complaintRepository.save(new Complaint(booking, booking.getCustomer(), req.getDescription().trim()));
    }

    @Transactional
    public Complaint updateStatus(Long id, ComplaintStatus status, String adminNote) {
        Complaint complaint = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        complaint.setStatus(status);
        complaint.setAdminNote(adminNote == null ? null : adminNote.trim());
        return complaintRepository.save(complaint);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getAll() {
        return complaintRepository.findAllByOrderByCreatedAtDesc();
    }
}
