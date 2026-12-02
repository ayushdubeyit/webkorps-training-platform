package com.webkorps.platform.training.projecttools.service;

import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.common.exception.TrainingFileTooLargeException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProjectToolDocumentStorageService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectToolDocumentStorageService.class);
    private static final String PDF_MIME_TYPE = "application/pdf";
    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucketName;
    private final long maxFileSizeBytes;

    public ProjectToolDocumentStorageService(
            S3Client s3Client,
            S3Presigner presigner,
            @Value("${aws.s3.bucket-name}") String bucketName,
            @Value("${app.project-tools.max-document-size:10MB}") DataSize maxFileSize) {
        this.s3Client = s3Client;
        this.presigner = presigner;
        this.bucketName = bucketName;
        this.maxFileSizeBytes = maxFileSize.toBytes();
    }

    @PostConstruct
    void validateConfiguration() {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("S3 bucket name is required");
        }
    }

    public StoredProjectToolDocument store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("A non-empty PDF document is required");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new TrainingFileTooLargeException("PDF exceeds the configured Project Tools document size");
        }
        String filename = sanitizeFilename(file.getOriginalFilename());
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".pdf")
                || !PDF_MIME_TYPE.equalsIgnoreCase(file.getContentType())) {
            throw new IllegalArgumentException("Project Tools document must be a PDF file");
        }
        validatePdfHeader(file);

        String key = "project-tools/documents/" + UUID.randomUUID() + ".pdf";
        try (InputStream input = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(PDF_MIME_TYPE)
                    .contentLength(file.getSize())
                    .serverSideEncryption(software.amazon.awssdk.services.s3.model.ServerSideEncryption.AES256)
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(input, file.getSize()));
        } catch (IOException | RuntimeException exception) {
            logStorageFailure("PutObject", exception);
            throw new TrainingFileStorageException("Unable to upload Project Tools PDF to S3", exception);
        }
        return new StoredProjectToolDocument(key, filename, file.getSize());
    }

    public String createReadUrl(String key, String filename) {
        validateKey(key);
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .responseContentType(PDF_MIME_TYPE)
                .responseContentDisposition("inline; filename=\"" + sanitizeFilename(filename) + "\"")
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10))
                .getObjectRequest(request)
                .build();
        try {
            return presigner.presignGetObject(presignRequest).url().toExternalForm();
        } catch (RuntimeException exception) {
            logStorageFailure("PresignGetObject", exception);
            throw new TrainingFileStorageException("Unable to create a Project Tools PDF access URL", exception);
        }
    }

    public void deleteQuietly(String key) {
        try {
            validateKey(key);
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(key).build());
        } catch (RuntimeException exception) {
            logStorageFailure("DeleteObjectCleanup", exception);
        }
    }

    private void logStorageFailure(String operation, Throwable failure) {
        Throwable rootCause = failure;
        while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
            rootCause = rootCause.getCause();
        }
        Integer awsStatus = rootCause instanceof AwsServiceException serviceException
                ? serviceException.statusCode() : null;
        String awsErrorCode = rootCause instanceof AwsServiceException serviceException
                && serviceException.awsErrorDetails() != null
                ? serviceException.awsErrorDetails().errorCode() : null;
        LOGGER.error("WTP project-tool S3 diagnostic: operation={} exceptionType={} rootCauseType={} awsStatusCode={} awsErrorCode={}",
                operation, failure.getClass().getSimpleName(), rootCause.getClass().getSimpleName(),
                awsStatus, awsErrorCode);
    }

    private void validatePdfHeader(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(1024);
            for (int index = 0; index <= header.length - 5; index++) {
                if (header[index] == '%' && header[index + 1] == 'P' && header[index + 2] == 'D'
                        && header[index + 3] == 'F' && header[index + 4] == '-') return;
            }
        } catch (IOException exception) {
            throw new TrainingFileStorageException("Unable to read Project Tools PDF", exception);
        }
        throw new IllegalArgumentException("Uploaded document does not have a valid PDF signature");
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Original PDF filename is required");
        }
        String normalized = originalFilename.replace('\\', '/');
        String filename = normalized.substring(normalized.lastIndexOf('/') + 1)
                .replaceAll("[\\r\\n\\p{Cntrl}]", "_").trim();
        if (filename.isBlank() || filename.length() > 255) {
            throw new IllegalArgumentException("PDF filename must be between 1 and 255 characters");
        }
        return filename;
    }

    private void validateKey(String key) {
        if (key == null || !key.matches("^project-tools/documents/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-"
                + "[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.pdf$")) {
            throw new TrainingFileStorageException("Invalid Project Tools PDF storage reference");
        }
    }
}
