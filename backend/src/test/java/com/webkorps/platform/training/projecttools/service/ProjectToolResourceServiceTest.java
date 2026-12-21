package com.webkorps.platform.training.projecttools.service;

import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.entity.enums.AccountStatus;
import com.webkorps.platform.identity.entity.enums.UserRole;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.training.projecttools.entity.ProjectToolResource;
import com.webkorps.platform.training.projecttools.repository.ProjectToolResourceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectToolResourceServiceTest {
    @Mock private ProjectToolResourceRepository repository;
    @Mock private UserRepository userRepository;
    @Mock private ProjectToolVideoStorageService videoStorage;
    @Mock private ProjectToolDocumentStorageService documentStorage;
    @InjectMocks private ProjectToolResourceService service;

    @Test
    void uploadedPdfIsPersistedAsEmployeeSharedDocumentMetadata() {
        User manager = new User();
        manager.setId(8L);
        manager.setEmail("manager@example.com");
        manager.setFullName("Test Manager");
        manager.setRole(UserRole.MANAGER);
        manager.setAccountStatus(AccountStatus.APPROVED);
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes());
        when(userRepository.findByEmail(manager.getEmail())).thenReturn(Optional.of(manager));
        when(documentStorage.store(pdf)).thenReturn(new StoredProjectToolDocument(
                "project-tools/documents/17ac1682-851d-43e8-a624-a5c9ec33dc74.pdf", "guide.pdf", pdf.getSize()));
        when(repository.saveAndFlush(any(ProjectToolResource.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(documentStorage.createReadUrl(any(), any())).thenReturn("https://signed.example/guide.pdf");

        var response = service.uploadDocument("microsoft-teams", pdf, "Teams guide", "Setup", "2.0", manager.getEmail());

        assertEquals("DOCUMENT", response.type());
        assertEquals("guide.pdf", response.fileName());
        assertEquals("2.0", response.version());
        assertEquals("https://signed.example/guide.pdf", response.fileReference());
        ArgumentCaptor<ProjectToolResource> resource = ArgumentCaptor.forClass(ProjectToolResource.class);
        verify(repository).saveAndFlush(resource.capture());
        assertEquals("DOCUMENT", resource.getValue().getType());
        assertEquals("project-tools/documents/17ac1682-851d-43e8-a624-a5c9ec33dc74.pdf", resource.getValue().getStorageKey());
    }

    @Test
    void listsSavedPdfMetadataWithPresignedReadUrl() {
        ProjectToolResource document = savedDocument();
        when(repository.findAllByToolIdAndTypeOrderByCreatedAtDescIdDesc("microsoft-outlook", "DOCUMENT"))
                .thenReturn(List.of(document));
        when(documentStorage.createReadUrl(document.getStorageKey(), document.getOriginalFilename()))
                .thenReturn("https://signed.example/outlook.pdf");

        var response = service.listDocuments("microsoft-outlook");

        assertEquals(1, response.size());
        assertEquals("outlook.pdf", response.get(0).fileName());
        assertEquals("https://signed.example/outlook.pdf", response.get(0).fileReference());
        verify(documentStorage).createReadUrl(document.getStorageKey(), document.getOriginalFilename());
    }

    @Test
    void propagatesPresignFailureWhenListingSavedPdf() {
        ProjectToolResource document = savedDocument();
        when(repository.findAllByToolIdAndTypeOrderByCreatedAtDescIdDesc("microsoft-outlook", "DOCUMENT"))
                .thenReturn(List.of(document));
        when(documentStorage.createReadUrl(document.getStorageKey(), document.getOriginalFilename()))
                .thenThrow(new TrainingFileStorageException("Unable to create a Project Tools PDF access URL"));

        assertThrows(TrainingFileStorageException.class, () -> service.listDocuments("microsoft-outlook"));
    }

    @Test
    void s3FailureDoesNotPersistDocumentMetadataOrReturnSuccess() {
        User manager = new User();
        manager.setId(8L);
        manager.setEmail("manager@example.com");
        manager.setRole(UserRole.MANAGER);
        manager.setAccountStatus(AccountStatus.APPROVED);
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes());
        when(userRepository.findByEmail(manager.getEmail())).thenReturn(Optional.of(manager));
        when(documentStorage.store(pdf)).thenThrow(new TrainingFileStorageException("Unable to upload Project Tools PDF to S3"));

        assertThrows(TrainingFileStorageException.class, () -> service.uploadDocument(
                "microsoft-outlook", pdf, "Outlook guide", "Setup", "1.0", manager.getEmail()));
        verify(repository, never()).saveAndFlush(any(ProjectToolResource.class));
    }

    @Test
    void databaseFailureCleansUpNewlyUploadedObject() {
        User manager = new User();
        manager.setId(8L);
        manager.setEmail("manager@example.com");
        manager.setRole(UserRole.MANAGER);
        manager.setAccountStatus(AccountStatus.APPROVED);
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes());
        String key = "project-tools/documents/17ac1682-851d-43e8-a624-a5c9ec33dc74.pdf";
        when(userRepository.findByEmail(manager.getEmail())).thenReturn(Optional.of(manager));
        when(documentStorage.store(pdf)).thenReturn(new StoredProjectToolDocument(key, "guide.pdf", pdf.getSize()));
        when(repository.saveAndFlush(any(ProjectToolResource.class))).thenThrow(new IllegalStateException("mock persistence failure"));

        assertThrows(IllegalStateException.class, () -> service.uploadDocument(
                "microsoft-outlook", pdf, "Outlook guide", "Setup", "1.0", manager.getEmail()));
        verify(documentStorage).deleteQuietly(key);
    }

    private ProjectToolResource savedDocument() {
        ProjectToolResource document = new ProjectToolResource();
        document.setId(9L);
        document.setToolId("microsoft-outlook");
        document.setType("DOCUMENT");
        document.setTitle("Outlook guide");
        document.setOriginalFilename("outlook.pdf");
        document.setStorageKey("project-tools/documents/17ac1682-851d-43e8-a624-a5c9ec33dc74.pdf");
        document.setMimeType("application/pdf");
        document.setVersion("1.0");
        document.setSizeBytes(32);
        return document;
    }
}
