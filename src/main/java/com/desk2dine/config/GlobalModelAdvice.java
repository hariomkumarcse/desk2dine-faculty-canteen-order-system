package com.desk2dine.config;

import com.desk2dine.model.User;
import com.desk2dine.service.UserService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Makes the signed-in user available to every page (used by the navigation bar). */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UserService users;

    public GlobalModelAdvice(UserService users) {
        this.users = users;
    }

    @ModelAttribute("currentUser")
    public User currentUser(Principal principal) {
        return principal == null ? null : users.findByUsername(principal.getName()).orElse(null);
    }
}
