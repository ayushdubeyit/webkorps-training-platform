package com.webkorps.platform.controller;

import com.webkorps.platform.identity.config.SecurityConfig;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.identity.service.CustomUserDetailsService;
import com.webkorps.platform.identity.service.JwtService;
import com.webkorps.platform.uspulse.service.UsPulseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Optional;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(com.webkorps.platform.uspulse.controller.UsPulseController.class)
@Import({SecurityConfig.class, WebSecurityTestConfig.class})
class UsPulseControllerSecurityTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean UsPulseService service;
    @MockitoBean CustomUserDetailsService userDetailsService;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;

    @Test
    void employeeAndManagerCanAccessTheSharedFeedButAnonymousUsersCannot() throws Exception {
        authenticate("employee-token", "employee@example.com", UserRole.EMPLOYEE);
        authenticate("manager-token", "manager@example.com", UserRole.MANAGER);

        mockMvc.perform(get("/api/v1/us-pulse/feed").header("Authorization", "Bearer employee-token"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/us-pulse/feed").header("Authorization", "Bearer manager-token"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/us-pulse/feed")).andExpect(status().isUnauthorized());
    }

    private void authenticate(String token, String email, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setFullName("Test User");
        user.setRole(role);
        user.setAccountStatus(AccountStatus.APPROVED);
        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(jwtService.isTokenValid(token, user)).thenReturn(true);
    }
}
