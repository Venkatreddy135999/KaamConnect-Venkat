package com.kaamconnect.service;

import com.kaamconnect.dto.CategoryRequest;
import com.kaamconnect.entity.ServiceCategory;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.exception.ResourceNotFoundException;
import com.kaamconnect.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ServiceCategory> getAll() {
        return categoryRepository.findAllByOrderByCategoryNameAsc();
    }

    @Transactional(readOnly = true)
    public ServiceCategory getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service category not found."));
    }

    @Transactional
    public ServiceCategory create(CategoryRequest req) {
        String name = req.getCategoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(name)) {
            throw new BusinessRuleException("Category '" + name + "' already exists.");
        }
        validateRateRange(req);
        ServiceCategory cat = new ServiceCategory(
                name,
                req.getDescription().trim(),
                sanitizeIcon(req.getIconClass()),
                req.getMinHourlyRate(),
                req.getMaxHourlyRate(),
                req.getBillingMethod().trim(),
                req.getMinBookingHours()
        );
        return categoryRepository.save(cat);
    }

    @Transactional
    public ServiceCategory update(Long id, CategoryRequest req) {
        ServiceCategory cat = getById(id);
        validateRateRange(req);
        cat.setCategoryName(req.getCategoryName().trim());
        cat.setDescription(req.getDescription().trim());
        cat.setIconClass(sanitizeIcon(req.getIconClass()));
        cat.setMinHourlyRate(req.getMinHourlyRate());
        cat.setMaxHourlyRate(req.getMaxHourlyRate());
        cat.setBillingMethod(req.getBillingMethod().trim());
        cat.setMinBookingHours(req.getMinBookingHours());
        return categoryRepository.save(cat);
    }

    @Transactional
    public void delete(Long id) {
        try {
            categoryRepository.deleteById(id);
            categoryRepository.flush();
        } catch (Exception ex) {
            throw new BusinessRuleException("Cannot delete this category because workers are currently assigned to it.");
        }
    }

    private void validateRateRange(CategoryRequest req) {
        if (req.getMaxHourlyRate().compareTo(req.getMinHourlyRate()) < 0) {
            throw new BusinessRuleException("Maximum hourly rate must be greater than or equal to minimum hourly rate.");
        }
    }

    private String sanitizeIcon(String iconClass) {
        if (iconClass == null || iconClass.isBlank()) {
            return "bi-tools";
        }
        String trimmed = iconClass.trim();
        return trimmed.startsWith("bi-") ? trimmed : "bi-tools";
    }
}
