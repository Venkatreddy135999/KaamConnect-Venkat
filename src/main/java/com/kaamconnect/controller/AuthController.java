package com.kaamconnect.controller;

import com.kaamconnect.dto.RegisterRequest;
import com.kaamconnect.entity.Role;
import com.kaamconnect.exception.BusinessRuleException;
import com.kaamconnect.service.AuthService;
import com.kaamconnect.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final AuthService authService;
    private final CategoryService categoryService;

    public AuthController(AuthService authService, CategoryService categoryService) {
        this.authService = authService;
        this.categoryService = categoryService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(value = "role", required = false) String roleParam, Model model) {
        RegisterRequest form = new RegisterRequest();
        if ("worker".equalsIgnoreCase(roleParam)) {
            form.setRole(Role.WORKER);
        }
        model.addAttribute("registerRequest", form);
        model.addAttribute("categories", categoryService.getAll());
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("registerRequest") RegisterRequest req,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAll());
            return "register";
        }
        try {
            authService.register(req);
            String msg = req.getRole() == Role.WORKER
                    ? "Worker account created! Please log in to complete your profile and start earning ₹500 bonuses every 5 jobs."
                    : "Account created! Log in now — your first booking automatically gets 30% OFF.";
            ra.addFlashAttribute("successMessage", msg);
            return "redirect:/login";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", categoryService.getAll());
            return "register";
        }
    }
}
