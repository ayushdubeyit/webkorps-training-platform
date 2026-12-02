package com.webkorps.platform.controller;

import com.webkorps.platform.common.exception.ApiError;
import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.dto.ProjectToolResourceResponse;
import com.webkorps.platform.training.projecttools.service.ProjectToolResourceService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ProjectToolResourceController {
    private final ProjectToolResourceService service;

    public ProjectToolResourceController(ProjectToolResourceService service) {
        this.service = service;
    }

    @GetMapping("/project-tools/{toolId}/videos")
    public List<ProjectToolResourceResponse> listVideos(@PathVariable String toolId) {
        return service.listVideos(toolId);
    }

    @GetMapping("/project-tools/{toolId}/documents")
    public List<ProjectToolResourceResponse> listDocuments(@PathVariable String toolId) {
        return service.listDocuments(toolId);
    }

    @PostMapping(value = "/manager/project-tools/{toolId}/videos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectToolResourceResponse uploadVideo(
            @PathVariable String toolId,
            @RequestPart("file") MultipartFile file,
            @RequestParam("title") @NotBlank String title,
            @RequestParam(required = false) String description,
            Authentication authentication) {
        return service.uploadVideo(toolId, file, title, description, authentication.getName());
    }

    @PostMapping(value = "/manager/project-tools/{toolId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectToolResourceResponse uploadDocument(
            @PathVariable String toolId,
            @RequestPart("file") MultipartFile file,
            @RequestParam("title") @NotBlank String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String version,
            Authentication authentication) {
        return service.uploadDocument(toolId, file, title, description, version, authentication.getName());
    }

    @PutMapping(value = "/manager/project-tools/{toolId}/videos/{videoId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProjectToolResourceResponse replaceVideo(
            @PathVariable String toolId,
            @PathVariable Long videoId,
            @RequestPart("file") MultipartFile file,
            @RequestParam("title") @NotBlank String title,
            @RequestParam(required = false) String description) {
        return service.replaceVideo(toolId, videoId, file, title, description);
    }

    @PutMapping(value = "/manager/project-tools/{toolId}/documents/{documentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProjectToolResourceResponse replaceDocument(
            @PathVariable String toolId,
            @PathVariable Long documentId,
            @RequestPart("file") MultipartFile file,
            @RequestParam("title") @NotBlank String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String version) {
        return service.replaceDocument(toolId, documentId, file, title, description, version);
    }

    @DeleteMapping("/manager/project-tools/{toolId}/videos/{videoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVideo(@PathVariable String toolId, @PathVariable Long videoId) {
        service.deleteVideo(toolId, videoId);
    }

    @DeleteMapping("/manager/project-tools/{toolId}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(@PathVariable String toolId, @PathVariable Long documentId) {
        service.deleteDocument(toolId, documentId);
    }

    @ExceptionHandler(TrainingFileStorageException.class)
    public ResponseEntity<ApiError> handleStorageFailure(TrainingFileStorageException exception) {
        ApiError error = new ApiError(HttpStatus.BAD_GATEWAY.value(), "Storage Error", exception.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
    }
}
