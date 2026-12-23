package com.kaamconnect.service;

import com.kaamconnect.dto.ProfileUpdateRequest;
import com.kaamconnect.entity.User;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final UserRepository userRepository;

    public CustomerService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = getById(userId);
        user.setFullName(req.getFullName().trim());
        user.setPhone(req.getPhone().trim());
        user.setCity(req.getCity().trim());
        return userRepository.save(user);
    }
}
