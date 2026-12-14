package com.Ticket.TicketResolver.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;

@Component
public class RoleAwareSuccessHandler implements AuthenticationSuccessHandler {
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String loginType = request.getParameter("loginType");
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if ("admin".equals(loginType) && !isAdmin) {
            request.getSession().invalidate();
            response.sendRedirect("/access-denied");
            return;
        }
        if ("client".equals(loginType) && isAdmin) {
            request.getSession().invalidate();
            response.sendRedirect("/access-denied");
            return;
        }
        response.sendRedirect(isAdmin ? "/admin/dashboard" : "/client/dashboard");
    }
}
