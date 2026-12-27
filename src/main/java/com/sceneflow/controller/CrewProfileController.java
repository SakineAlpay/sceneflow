package com.sceneflow.controller;

import com.sceneflow.service.impl.CrewProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/crew/account")
public class CrewProfileController {
    private final CrewProfileService profiles;

    @PostMapping("/name")
    public String rename(Authentication account,@RequestParam String fullName,RedirectAttributes flash) {
        try {
            profiles.rename(account.getName(),fullName);
            flash.addFlashAttribute("profileSaved",true);
        } catch(IllegalArgumentException ex) {
            flash.addFlashAttribute("nameError",ex.getMessage());
        }
        return "redirect:/crew/account";
    }

    @PostMapping("/password")
    public String password(Authentication account,@RequestParam String currentPassword,
            @RequestParam String newPassword,@RequestParam String repeatPassword,
            HttpServletRequest request,HttpServletResponse response,RedirectAttributes flash) {
        try {
            profiles.changePassword(account.getName(),currentPassword,newPassword,repeatPassword);
        } catch(IllegalArgumentException ex) {
            flash.addFlashAttribute("passwordError",ex.getMessage());
            return "redirect:/crew/account";
        }
        new SecurityContextLogoutHandler().logout(request,response,account);
        return "redirect:/login?passwordChanged";
    }
}
