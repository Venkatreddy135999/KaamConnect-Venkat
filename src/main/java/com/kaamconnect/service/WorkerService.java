package com.kaamconnect.service;

import com.kaamconnect.dto.AvailabilityRequest;
import com.kaamconnect.dto.WorkerProfileRequest;
import com.kaamconnect.entity.ServiceCategory;
import com.kaamconnect.entity.WorkerAvailability;
import com.kaamconnect.entity.WorkerIncentive;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.WorkerAvailabilityRepository;
import com.kaamconnect.repository.WorkerIncentiveRepository;
import com.kaamconnect.repository.WorkerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
public class WorkerService {

    private final WorkerRepository workerRepository;
    private final WorkerAvailabilityRepository availabilityRepository;
    private final WorkerIncentiveRepository incentiveRepository;
    private final CategoryService categoryService;
    private final FileStorageService fileStorageService;

    public WorkerService(WorkerRepository workerRepository,
                         WorkerAvailabilityRepository availabilityRepository,
                         WorkerIncentiveRepository incentiveRepository,
                         CategoryService categoryService,
                         FileStorageService fileStorageService) {
        this.workerRepository = workerRepository;
        this.availabilityRepository = availabilityRepository;
        this.incentiveRepository = incentiveRepository;
        this.categoryService = categoryService;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public WorkerProfile getById(Long id) {
        return workerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Worker profile not found."));
    }

    @Transactional(readOnly = true)
    public WorkerProfile getByUserId(Long userId) {
        return workerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Worker profile not found for this account."));
    }

    @Transactional(readOnly = true)
    public List<WorkerProfile> getFeaturedWorkers() {
        return workerRepository.findTop6ByVerifiedTrueAndAvailableTrueOrderByAvgRatingDescCompletedJobsCountDesc();
    }

    @Transactional(readOnly = true)
    public List<WorkerProfile> getAllForAdmin() {
        return workerRepository.findAllByOrderByVerifiedAscIdDesc();
    }

    @Transactional(readOnly = true)
    public Page<WorkerProfile> search(Long categoryId, String keyword, String location,
                                      BigDecimal minPrice, BigDecimal maxPrice,
                                      Double minRating, Integer minExp,
                                      boolean onlyAvailable, String sortBy, int page, int size) {
        Sort sort = switch (sortBy == null ? "rating" : sortBy) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "experience" -> Sort.by(Sort.Direction.DESC, "experience");
            case "jobs" -> Sort.by(Sort.Direction.DESC, "completedJobsCount");
            default -> Sort.by(Sort.Direction.DESC, "verified", "avgRating", "completedJobsCount");
        };
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(24, Math.max(1, size)), sort);
        return workerRepository.searchWorkers(
                categoryId,
                keyword == null ? "" : keyword.trim(),
                location == null ? "" : location.trim(),
                minPrice,
                maxPrice,
                minRating,
                minExp,
                onlyAvailable,
                pageable
        );
    }

    @Transactional
    public WorkerProfile updateProfile(Long userId, WorkerProfileRequest req, MultipartFile photo) {
        WorkerProfile profile = getByUserId(userId);
        ServiceCategory category = categoryService.getById(req.getCategoryId());
        profile.setCategory(category);
        profile.setDescription(req.getDescription().trim());
        profile.setExperience(req.getExperience());
        profile.setPrice(req.getPrice());
        profile.setBillingNote(req.getBillingNote() != null && !req.getBillingNote().isBlank()
                ? req.getBillingNote().trim()
                : category.getBillingMethod());
        profile.setLocation(req.getLocation().trim());
        profile.setAvailable(req.isAvailable());

        if (req.getSkillsCsv() != null) {
            profile.replaceSkills(Arrays.stream(req.getSkillsCsv().split(",")).toList());
        }

        if (photo != null && !photo.isEmpty()) {
            String storedPath = fileStorageService.storeProfilePhoto(photo);
            if (storedPath != null) {
                profile.setProfileImage(storedPath);
            }
        }
        return workerRepository.save(profile);
    }

    @Transactional
    public void toggleAvailability(Long userId) {
        WorkerProfile profile = getByUserId(userId);
        profile.setAvailable(!profile.isAvailable());
        workerRepository.save(profile);
    }

    @Transactional
    public WorkerAvailability addAvailability(Long userId, AvailabilityRequest req) {
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BusinessRuleException("End time must be after start time.");
        }
        if (req.getAvailableDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Availability date cannot be in the past.");
        }
        WorkerProfile profile = getByUserId(userId);
        WorkerAvailability slot = new WorkerAvailability(
                profile, req.getAvailableDate(), req.getStartTime(), req.getEndTime());
        return availabilityRepository.save(slot);
    }

    @Transactional
    public void removeAvailability(Long userId, Long slotId) {
        WorkerProfile profile = getByUserId(userId);
        availabilityRepository.findById(slotId).ifPresent(slot -> {
            if (slot.getWorker().getId().equals(profile.getId())) {
                availabilityRepository.delete(slot);
            }
        });
    }

    @Transactional(readOnly = true)
    public List<WorkerAvailability> getUpcomingAvailability(Long workerId) {
        return availabilityRepository
                .findByWorkerIdAndAvailableDateGreaterThanEqualOrderByAvailableDateAscStartTimeAsc(
                        workerId, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<WorkerIncentive> getIncentives(Long workerId) {
        return incentiveRepository.findByWorkerIdOrderByMilestoneNumberDesc(workerId);
    }

    @Transactional
    public WorkerProfile setVerified(Long workerId, boolean verified) {
        WorkerProfile profile = getById(workerId);
        profile.setVerified(verified);
        return workerRepository.save(profile);
    }
}
