package com.kaamconnect.service;

import com.kaamconnect.dto.RegisterRequest;
import com.kaamconnect.entity.Role;
import com.kaamconnect.entity.ServiceCategory;
import com.kaamconnect.entity.User;
import com.kaamconnect.entity.WorkerProfile;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.repository.CategoryRepository;
import com.kaamconnect.repository.UserRepository;
import com.kaamconnect.repository.WorkerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final WorkerRepository workerRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository,
                       CategoryRepository categoryRepository,
                       WorkerRepository workerRepository,
                       PasswordEncoder passwordEncoder,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.workerRepository = workerRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public User register(RegisterRequest req) {
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("An account with this email already exists.");
        }
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BusinessRuleException("Passwords do not match.");
        }
        if (req.getRole() == Role.ADMIN) {
            throw new BusinessRuleException("Admin accounts cannot be self-registered.");
        }

        User user = new User(
                req.getFullName().trim(),
                email,
                req.getPhone().trim(),
                passwordEncoder.encode(req.getPassword()),
                req.getRole(),
                req.getCity().trim()
        );
        user = userRepository.save(user);

        if (req.getRole() == Role.WORKER) {
            createInitialWorkerProfile(user, req);
            notificationService.notify(
                    user,
                    "Welcome to KaamConnect! Complete your profile and wait for admin verification to receive top visibility. Earn ₹500 bonus every 5 completed jobs!",
                    "/worker/profile"
            );
        } else {
            notificationService.notify(
                    user,
                    "Welcome to KaamConnect! Enjoy 30% OFF on your first worker booking — applied automatically at checkout.",
                    "/customer/search"
            );
        }

        return user;
    }

    private void createInitialWorkerProfile(User user, RegisterRequest req) {
        ServiceCategory category = req.getCategoryId() != null
                ? categoryRepository.findById(req.getCategoryId())
                .orElseGet(() -> categoryRepository.findAllByOrderByCategoryNameAsc().get(0))
                : categoryRepository.findAllByOrderByCategoryNameAsc().get(0);

        WorkerProfile profile = new WorkerProfile();
        profile.setUser(user);
        profile.setCategory(category);
        profile.setLocation(user.getCity());
        profile.setExperience(req.getExperience() != null ? Math.max(0, req.getExperience()) : 1);
        BigDecimal rate = req.getHourlyRate() != null && req.getHourlyRate().compareTo(new BigDecimal("50")) >= 0
                ? req.getHourlyRate()
                : category.getMinHourlyRate();
        profile.setPrice(rate);
        profile.setBillingNote(category.getBillingMethod());
        profile.setDescription(req.getBio() != null && req.getBio().trim().length() >= 20
                ? req.getBio().trim()
                : "Reliable " + category.getCategoryName() + " available across " + user.getCity()
                + " for home and commercial service calls.");
        profile.setProfileImage("/images/default-avatar.svg");
        profile.setVerified(false);
        profile.setAvailable(true);

        if (req.getSkillsCsv() != null && !req.getSkillsCsv().isBlank()) {
            profile.replaceSkills(Arrays.stream(req.getSkillsCsv().split(",")).toList());
        } else {
            profile.replaceSkills(Arrays.asList(category.getCategoryName(), "On-site repair"));
        }
        workerRepository.save(profile);
    }
}
