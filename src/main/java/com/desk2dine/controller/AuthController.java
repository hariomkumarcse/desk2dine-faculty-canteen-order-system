package com.desk2dine.controller;

import com.desk2dine.dto.RegisterForm;
import com.desk2dine.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
public class AuthController {

    private final UserService users;

    @Value("${desk2dine.seed-demo-data:false}")
    private boolean demoMode;

    public AuthController(UserService users) {
        this.users = users;
    }

    /** Send each role to its own home page. */
    @GetMapping("/")
    public String home(Authentication auth) {
        boolean staff = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return staff ? "redirect:/staff/dashboard" : "redirect:/faculty/dashboard";
    }

    @GetMapping("/login")
    public String login(Authentication auth, Model model) {
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/";
        }
        model.addAttribute("demoMode", demoMode);
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication auth, Model model) {
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "redirect:/";
        }
        model.addAttribute("form", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result,
                           RedirectAttributes redirect) {
        if (!Objects.equals(form.getPassword(), form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Passwords do not match");
        }
        if (form.getUsername() != null && users.usernameTaken(form.getUsername().trim())) {
            result.rejectValue("username", "taken", "This username is already taken");
        }
        if (result.hasErrors()) {
            return "register";
        }
        users.registerFaculty(form);
        redirect.addFlashAttribute("success", "Account created. Please sign in.");
        return "redirect:/login";
    }
}
