package com.gustavo.aestheticsapi.security;

import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.repository.EstablishmentRepository;
import com.gustavo.aestheticsapi.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final EstablishmentRepository establishmentRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");

        if (email == null || !establishmentRepository.existsByOwnerEmail(email)) {
            response.sendRedirect(frontendUrl + "/login?error=unauthorized");
            return;
        }

        User owner = userRepository.findByEmail(email).orElse(null);
        if (owner == null) {
            response.sendRedirect(frontendUrl + "/login?error=owner_not_found");
            return;
        }

        String token = jwtService.generateToken(owner);
        response.sendRedirect(frontendUrl + "/dashboard?token=" + token);
    }
}
