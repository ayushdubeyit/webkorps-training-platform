package com.webkorps.platform.controller;

import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.dto.ProjectToolResourceResponse;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.identity.service.CustomUserDetailsService;
import com.webkorps.platform.identity.service.JwtService;
import com.webkorps.platform.training.projecttools.service.ProjectToolResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectToolResourceController.class)
@Import({com.webkorps.platform.identity.config.SecurityConfig.class, WebSecurityTestConfig.class})
class ProjectToolResourceControllerSecurityTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private ProjectToolResourceService service;
    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserRepository userRepository;

    @Test
    void approvedManagerCanUploadProjectToolPdf() throws Exception {
        String token = "approved-manager-token";
        authenticate(token, "manager@example.com", UserRole.MANAGER);
        when(service.uploadDocument(eq("microsoft-outlook"), any(MultipartFile.class), eq("Outlook guide"),
                eq("Setup"), eq("1.0"), eq("manager@example.com")))
                .thenReturn(new ProjectToolResourceResponse(3L, "microsoft-outlook", "DOCUMENT", "Outlook guide",
                        "Setup", "guide.pdf", "application/pdf", "1.0", 20L, null,
                        "https://signed.example/guide.pdf"));

        mockMvc.perform(multipart("/api/v1/manager/project-tools/microsoft-outlook/documents")
                        .file(new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes()))
                        .param("title", "Outlook guide")
                        .param("description", "Setup")
                        .param("version", "1.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.toolId").value("microsoft-outlook"))
                .andExpect(jsonPath("$.type").value("DOCUMENT"))
                .andExpect(jsonPath("$.fileName").value("guide.pdf"));
    }

    @Test
    void approvedEmployeeCanListSharedProjectToolPdfsButCannotUpload() throws Exception {
        String token = "approved-employee-token";
        authenticate(token, "employee@example.com", UserRole.EMPLOYEE);
        when(service.listDocuments("microsoft-teams")).thenReturn(List.of(new ProjectToolResourceResponse(
                3L, "microsoft-teams", "DOCUMENT", "Teams guide", null, "guide.pdf", "application/pdf",
                "1.0", 20L, null, "https://signed.example/guide.pdf")));

        mockMvc.perform(get("/api/v1/project-tools/microsoft-teams/documents")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("guide.pdf"));
        mockMvc.perform(multipart("/api/v1/manager/project-tools/microsoft-teams/documents")
                        .file(new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes()))
                        .param("title", "Teams guide")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotListProjectToolPdfs() throws Exception {
        mockMvc.perform(get("/api/v1/project-tools/microsoft-teams/documents"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedManagerDocumentUploadReturnsStructured401() throws Exception {
        mockMvc.perform(multipart("/api/v1/manager/project-tools/microsoft-outlook/documents")
                        .file(new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes()))
                        .param("title", "Outlook guide"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void missingMultipartFileReturnsBadRequestForManager() throws Exception {
        String token = "approved-manager-token";
        authenticate(token, "manager@example.com", UserRole.MANAGER);

        mockMvc.perform(multipart("/api/v1/manager/project-tools/microsoft-outlook/documents")
                        .param("title", "Outlook guide")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void s3FailureReturnsStructuredErrorInsteadOfUploadSuccess() throws Exception {
        String token = "approved-manager-token";
        authenticate(token, "manager@example.com", UserRole.MANAGER);
        when(service.uploadDocument(eq("microsoft-outlook"), any(MultipartFile.class), eq("Outlook guide"),
                eq(null), eq("1.0"), eq("manager@example.com")))
                .thenThrow(new TrainingFileStorageException("Unable to upload Project Tools PDF to S3"));

        mockMvc.perform(multipart("/api/v1/manager/project-tools/microsoft-outlook/documents")
                        .file(new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes()))
                        .param("title", "Outlook guide")
                        .param("version", "1.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Storage Error"));
    }

    @Test
    void presignFailureOnDocumentListingReturnsStructured502() throws Exception {
        String token = "approved-employee-token";
        authenticate(token, "employee@example.com", UserRole.EMPLOYEE);
        when(service.listDocuments("microsoft-outlook"))
                .thenThrow(new TrainingFileStorageException("Unable to create a Project Tools PDF access URL"));

        mockMvc.perform(get("/api/v1/project-tools/microsoft-outlook/documents")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Storage Error"));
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
