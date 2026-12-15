package com.sceneflow.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationSuccessHandler
        implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException, ServletException {

        String contextPath = request.getContextPath();

        boolean isDirector = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_DIRECTOR"));

        boolean isCrewMember = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CREW_MEMBER"));

        if (isDirector) {
            response.sendRedirect(contextPath + "/director/dashboard");
        } else if (isCrewMember) {
            response.sendRedirect(contextPath + "/crew/dashboard");
        } else {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }
}