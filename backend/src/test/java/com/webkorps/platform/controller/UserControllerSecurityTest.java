package com.webkorps.platform.controller;

import com.webkorps.platform.identity.config.SecurityConfig;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.identity.service.CustomUserDetailsService;
import com.webkorps.platform.identity.service.JwtService;
import com.webkorps.platform.identity.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, WebSecurityTestConfig.class, UserService.class})
class UserControllerSecurityTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserRepository userRepository;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void employeeCanReadOwnProfile() throws Exception {
        authenticate("employee-token", "employee@wtp.test", UserRole.EMPLOYEE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(
                1L, "employee@wtp.test", UserRole.EMPLOYEE)));

        mockMvc.perform(get("/api/v1/users/1")
                        .header("Authorization", "Bearer employee-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("employee@wtp.test"));
    }

    @Test
    void employeeCannotReadAnotherEmployeeProfile() throws Exception {
        authenticate("employee-token", "employee@wtp.test", UserRole.EMPLOYEE);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(
                2L, "other@wtp.test", UserRole.EMPLOYEE)));

        mockMvc.perform(get("/api/v1/users/2")
                        .header("Authorization", "Bearer employee-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCanReadEmployeeProfile() throws Exception {
        authenticate("manager-token", "manager@wtp.test", UserRole.MANAGER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(
                2L, "employee@wtp.test", UserRole.EMPLOYEE)));

        mockMvc.perform(get("/api/v1/users/2")
                        .header("Authorization", "Bearer manager-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));
    }

    @Test
    void managerCannotReadAnotherManagerProfile() throws Exception {
        authenticate("manager-token", "manager@wtp.test", UserRole.MANAGER);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user(
                3L, "other-manager@wtp.test", UserRole.MANAGER)));

        mockMvc.perform(get("/api/v1/users/3")
                        .header("Authorization", "Bearer manager-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyManagersCanReadUserCollection() throws Exception {
        authenticate("employee-token", "employee@wtp.test", UserRole.EMPLOYEE);
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer employee-token"))
                .andExpect(status().isForbidden());

        authenticate("manager-token", "manager@wtp.test", UserRole.MANAGER);
        when(userRepository.findAll()).thenReturn(List.of(
                user(2L, "employee@wtp.test", UserRole.EMPLOYEE)));
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer manager-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("employee@wtp.test"));
    }

    @Test
    void anonymousUserCannotReadProfileOrCollection() throws Exception {
        mockMvc.perform(get("/api/v1/users/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
    }

    private void authenticate(String token, String email, UserRole role) {
        User principal = user(role == UserRole.MANAGER ? 9L : 1L, email, role);
        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(principal));
        when(jwtService.isTokenValid(token, principal)).thenReturn(true);
    }

    private User user(Long id, String email, UserRole role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setFullName("Test User");
        user.setRole(role);
        user.setAccountStatus(AccountStatus.APPROVED);
        return user;
    }
}
