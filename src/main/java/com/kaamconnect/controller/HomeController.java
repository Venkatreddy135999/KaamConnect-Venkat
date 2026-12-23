package com.kaamconnect.controller;

import com.kaamconnect.service.CategoryService;
import com.kaamconnect.service.WorkerService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class HomeController {

    private final CategoryService categoryService;
    private final WorkerService workerService;

    public HomeController(CategoryService categoryService, WorkerService workerService) {
        this.categoryService = categoryService;
        this.workerService = workerService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("categories", categoryService.getAll());
        model.addAttribute("featuredWorkers", workerService.getFeaturedWorkers());
        return "index";
    }

    @GetMapping("/services")
    public String services(Model model) {
        model.addAttribute("categories", categoryService.getAll());
        return "services";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }

    @GetMapping("/health")
    @ResponseBody
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "KaamConnect"));
    }

    @GetMapping("/error")
    public String error(@RequestParam(value = "status", required = false) Integer status, Model model) {
        int code = status != null ? status : 404;
        model.addAttribute("statusCode", code);
        model.addAttribute("errorTitle", code == 403 ? "Access Restricted" : "Page Unavailable");
        model.addAttribute("errorMessage", code == 403
                ? "Please sign in with the right account role to view this page."
                : "We couldn't find the page you were looking for.");
        return "error";
    }
}
