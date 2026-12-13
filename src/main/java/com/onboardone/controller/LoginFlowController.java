package com.onboardone.controller;

import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.ui.Model;

import jakarta.servlet.http.HttpSession;

@Controller
public class LoginFlowController {

    private static final String LOGIN_USERNAME_SESSION_KEY = "LOGIN_FLOW_USERNAME";

    @PostMapping("/login/continue")
    public String continueLogin(
            @RequestParam("username") String username,
            HttpSession session) {

        if (!StringUtils.hasText(username)) {
            return "redirect:/login";
        }

        session.setAttribute(LOGIN_USERNAME_SESSION_KEY, username.trim());
        return "redirect:/login/password";
    }

    @GetMapping("/login/password")
    public String showPasswordPage(HttpSession session, Model model) {

        String username = (String) session.getAttribute(LOGIN_USERNAME_SESSION_KEY);

        if (!StringUtils.hasText(username)) {
            return "redirect:/login";
        }

        model.addAttribute("loginUsername", username);
        return "login-password";
    }
}
