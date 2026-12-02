package com.webkorps.platform.training.projecttools.service;

import com.webkorps.platform.common.exception.ResourceNotFoundException;
import com.webkorps.platform.dto.ProjectToolResourceResponse;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.training.projecttools.entity.ProjectToolResource;
import com.webkorps.platform.training.projecttools.repository.ProjectToolResourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ProjectToolResourceService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectToolResourceService.class);
    private static final Set<String> SUPPORTED_TOOL_IDS = Set.of(
            "microsoft-teams", "microsoft-outlook", "slack", "zoom", "google-meet",
            "jira", "trello", "asana", "microsoft-planner", "confluence", "sharepoint",
            "google-drive", "github", "gitlab", "azure-devops", "teamviewer", "anydesk",
            "remotepc", "remote-captain");

    private final ProjectToolResourceRepository repository;
    private final UserRepository userRepository;
    private final ProjectToolVideoStorageService storage;
    private final ProjectToolDocumentStorageService documentStorage;

    public ProjectToolResourceService(ProjectToolResourceRepository repository,
                                      UserRepository userRepository,
                                      ProjectToolVideoStorageService storage,
                                      ProjectToolDocumentStorageService documentStorage) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.storage = storage;
        this.documentStorage = documentStorage;
    }

    @Transactional(readOnly = true)
    public List<ProjectToolResourceResponse> listVideos(String toolId) {
        requireSupportedTool(toolId);
        return repository.findAllByToolIdAndTypeOrderByCreatedAtDescIdDesc(toolId, "VIDEO")
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectToolResourceResponse> listDocuments(String toolId) {
        requireSupportedTool(toolId);
        try {
            return repository.findAllByToolIdAndTypeOrderByCreatedAtDescIdDesc(toolId, "DOCUMENT")
                    .stream().map(this::toResponse).toList();
        } catch (RuntimeException exception) {
            logFailure("ListDocumentsAndSignUrls", exception);
            throw exception;
        }
    }

    @Transactional
    public ProjectToolResourceResponse uploadVideo(String toolId, MultipartFile file,
                                                    String title, String description,
                                                    String managerEmail) {
        requireSupportedTool(toolId);
        User manager = findUploader(managerEmail);
        String normalizedTitle = requireTitle(title, "Video");
        StoredProjectToolVideo stored = storage.store(file);
        boolean cleanupRegistered = registerRollbackCleanup(stored.storageKey());
        try {
            ProjectToolResource resource = new ProjectToolResource();
            resource.setToolId(toolId);
            resource.setType("VIDEO");
            resource.setTitle(normalizedTitle);
            resource.setDescription(trimDescription(description));
            resource.setOriginalFilename(stored.originalFilename());
            resource.setStorageKey(stored.storageKey());
            resource.setMimeType("video/mp4");
            resource.setSizeBytes(stored.sizeBytes());
            resource.setUploadedBy(manager);
            return toResponse(repository.saveAndFlush(resource));
        } catch (RuntimeException exception) {
            if (!cleanupRegistered) storage.deleteQuietly(stored.storageKey());
            throw exception;
        }
    }

    @Transactional
    public ProjectToolResourceResponse replaceVideo(String toolId, Long resourceId,
                                                    MultipartFile file, String title,
                                                    String description) {
        requireSupportedTool(toolId);
        ProjectToolResource existing = findResource(toolId, resourceId, "VIDEO");
        String normalizedTitle = requireTitle(title, "Video");
        StoredProjectToolVideo stored = storage.store(file);
        String previousKey = existing.getStorageKey();
        boolean cleanupRegistered = registerRollbackCleanup(stored.storageKey());
        try {
            existing.setTitle(normalizedTitle);
            existing.setDescription(trimDescription(description));
            existing.setOriginalFilename(stored.originalFilename());
            existing.setStorageKey(stored.storageKey());
            existing.setMimeType("video/mp4");
            existing.setSizeBytes(stored.sizeBytes());
            ProjectToolResourceResponse response = toResponse(repository.saveAndFlush(existing));
            deleteAfterCommit(previousKey);
            return response;
        } catch (RuntimeException exception) {
            if (!cleanupRegistered) storage.deleteQuietly(stored.storageKey());
            throw exception;
        }
    }

    @Transactional
    public void deleteVideo(String toolId, Long resourceId) {
        requireSupportedTool(toolId);
        ProjectToolResource resource = findResource(toolId, resourceId, "VIDEO");
        repository.delete(resource);
        deleteAfterCommit(resource.getStorageKey());
    }

    @Transactional
    public ProjectToolResourceResponse uploadDocument(String toolId, MultipartFile file,
                                                      String title, String description,
                                                      String version, String managerEmail) {
        requireSupportedTool(toolId);
        User manager = findUploader(managerEmail);
        String normalizedTitle = requireTitle(title, "Document");
        StoredProjectToolDocument stored = documentStorage.store(file);
        boolean cleanupRegistered = registerDocumentRollbackCleanup(stored.storageKey());
        try {
            ProjectToolResource resource = new ProjectToolResource();
            resource.setToolId(toolId);
            resource.setType("DOCUMENT");
            resource.setTitle(normalizedTitle);
            resource.setDescription(trimDescription(description));
            resource.setOriginalFilename(stored.originalFilename());
            resource.setStorageKey(stored.storageKey());
            resource.setMimeType("application/pdf");
            resource.setVersion(trimVersion(version));
            resource.setSizeBytes(stored.sizeBytes());
            resource.setUploadedBy(manager);
            return toResponse(repository.saveAndFlush(resource));
        } catch (RuntimeException exception) {
            logFailure("PersistDocumentMetadataOrBuildResponse", exception);
            if (!cleanupRegistered) documentStorage.deleteQuietly(stored.storageKey());
            throw exception;
        }
    }

    @Transactional
    public ProjectToolResourceResponse replaceDocument(String toolId, Long resourceId,
                                                       MultipartFile file, String title,
                                                       String description, String version) {
        requireSupportedTool(toolId);
        ProjectToolResource existing = findResource(toolId, resourceId, "DOCUMENT");
        String normalizedTitle = requireTitle(title, "Document");
        StoredProjectToolDocument stored = documentStorage.store(file);
        String previousKey = existing.getStorageKey();
        boolean cleanupRegistered = registerDocumentRollbackCleanup(stored.storageKey());
        try {
            existing.setTitle(normalizedTitle);
            existing.setDescription(trimDescription(description));
            existing.setOriginalFilename(stored.originalFilename());
            existing.setStorageKey(stored.storageKey());
            existing.setMimeType("application/pdf");
            existing.setVersion(trimVersion(version));
            existing.setSizeBytes(stored.sizeBytes());
            ProjectToolResourceResponse response = toResponse(repository.saveAndFlush(existing));
            deleteDocumentAfterCommit(previousKey);
            return response;
        } catch (RuntimeException exception) {
            if (!cleanupRegistered) documentStorage.deleteQuietly(stored.storageKey());
            throw exception;
        }
    }

    @Transactional
    public void deleteDocument(String toolId, Long resourceId) {
        requireSupportedTool(toolId);
        ProjectToolResource resource = findResource(toolId, resourceId, "DOCUMENT");
        repository.delete(resource);
        deleteDocumentAfterCommit(resource.getStorageKey());
    }

    private ProjectToolResource findResource(String toolId, Long resourceId, String expectedType) {
        return repository.findById(resourceId)
                .filter(resource -> resource.getToolId().equals(toolId) && expectedType.equals(resource.getType()))
                .orElseThrow(() -> new ResourceNotFoundException("Project Tools resource was not found"));
    }

    private User findUploader(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Manager account was not found"));
    }

    private void requireSupportedTool(String toolId) {
        if (toolId == null || !SUPPORTED_TOOL_IDS.contains(toolId.toLowerCase(Locale.ROOT))) {
            throw new ResourceNotFoundException("Project Tool was not found");
        }
    }

    private String requireTitle(String title, String resourceType) {
        String normalized = title == null ? "" : title.trim();
        if (normalized.isBlank() || normalized.length() > 200) {
            throw new IllegalArgumentException(resourceType + " title must be between 1 and 200 characters");
        }
        return normalized;
    }

    private String trimVersion(String version) {
        String normalized = version == null || version.isBlank() ? "1.0" : version.trim();
        if (normalized.length() > 30) {
            throw new IllegalArgumentException("Document version must be at most 30 characters");
        }
        return normalized;
    }

    private String trimDescription(String description) {
        if (description == null || description.isBlank()) return null;
        String normalized = description.trim();
        if (normalized.length() > 1000) {
            throw new IllegalArgumentException("Video description must be at most 1000 characters");
        }
        return normalized;
    }

    private ProjectToolResourceResponse toResponse(ProjectToolResource resource) {
        return new ProjectToolResourceResponse(resource.getId(), resource.getToolId(), resource.getType(),
                resource.getTitle(), resource.getDescription(), resource.getOriginalFilename(),
                resource.getMimeType(), resource.getVersion(), resource.getSizeBytes(), resource.getCreatedAt(),
                "DOCUMENT".equals(resource.getType())
                        ? documentStorage.createReadUrl(resource.getStorageKey(), resource.getOriginalFilename())
                        : storage.createReadUrl(resource.getStorageKey(), resource.getOriginalFilename()));
    }

    private boolean registerRollbackCleanup(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return false;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) storage.deleteQuietly(storageKey);
            }
        });
        return true;
    }

    private void deleteAfterCommit(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Database transaction synchronization is required for S3 cleanup");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) storage.deleteQuietly(storageKey);
            }
        });
    }

    private boolean registerDocumentRollbackCleanup(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return false;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) documentStorage.deleteQuietly(storageKey);
            }
        });
        return true;
    }

    private void deleteDocumentAfterCommit(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Database transaction synchronization is required for S3 cleanup");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) documentStorage.deleteQuietly(storageKey);
            }
        });
    }

    private void logFailure(String operation, Throwable failure) {
        Throwable rootCause = failure;
        while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
            rootCause = rootCause.getCause();
        }
        LOGGER.error("WTP project-tool document diagnostic: operation={} exceptionType={} rootCauseType={}",
                operation, failure.getClass().getSimpleName(), rootCause.getClass().getSimpleName());
    }
}
