package com.webkorps.platform.identity.service;

import com.webkorps.platform.common.exception.InvalidAccountStatusException;
import com.webkorps.platform.dto.LoginRequest;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {
    @Mock AuthenticationManager authenticationManager;
    @Mock UserRepository userRepository;
    @Mock JwtService jwtService;
    @InjectMocks LoginService service;

    @Test
    void approvedAccountReceivesToken() {
        User user = user(AccountStatus.APPROVED);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("signed-token");

        var response = service.login(new LoginRequest(user.getEmail(), "password"));

        assertEquals("signed-token", response.accessToken());
        assertEquals(UserRole.EMPLOYEE, response.role());
        verify(authenticationManager).authenticate(any(Authentication.class));
    }

    @Test
    void pendingAccountReceivesApprovalMessageWithoutToken() {
        assertBlocked(AccountStatus.PENDING, "awaiting manager approval");
    }

    @Test
    void rejectedAccountReceivesRejectionMessageWithoutToken() {
        assertBlocked(AccountStatus.REJECTED, "registration was rejected");
    }

    @Test
    void suspendedAccountReceivesSuspensionMessageWithoutToken() {
        assertBlocked(AccountStatus.SUSPENDED, "account is suspended");
    }

    private void assertBlocked(AccountStatus status, String expectedMessage) {
        User user = user(status);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class,
                () -> service.login(new LoginRequest(user.getEmail(), "password")));

        assertTrue(exception.getMessage().contains(expectedMessage));
        verify(jwtService, org.mockito.Mockito.never()).generateToken(any(User.class));
    }

    private User user(AccountStatus status) {
        User user = new User();
        user.setId(9L);
        user.setFullName("Test Employee");
        user.setEmail("employee@example.test");
        user.setRole(UserRole.EMPLOYEE);
        user.setAccountStatus(status);
        return user;
    }
}
