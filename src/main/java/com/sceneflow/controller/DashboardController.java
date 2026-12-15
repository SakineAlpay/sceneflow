package com.sceneflow.controller;

import com.sceneflow.entity.User;
import com.sceneflow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final UserService userService;

    @GetMapping("/director/dashboard")
    public String directorDashboard(Model model, Principal principal) {

        User user = userService.findByEmail(principal.getName());

        model.addAttribute("fullName", user.getFullName());

        return "director/dashboard";
    }

    @GetMapping("/crew/dashboard")
    public String crewDashboard(Model model, Principal principal) {

        User user = userService.findByEmail(principal.getName());

        model.addAttribute("fullName", user.getFullName());

        return "crew/dashboard";
    }
}