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
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProjectToolVideoStorageService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProjectToolVideoStorageService.class);
    private static final String VIDEO_MIME_TYPE = "video/mp4";
    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucketName;
    private final long maxFileSizeBytes;

    public ProjectToolVideoStorageService(
            S3Client s3Client,
            S3Presigner presigner,
            @Value("${aws.s3.bucket-name}") String bucketName,
            @Value("${app.project-tools.max-video-size:200MB}") DataSize maxFileSize) {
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

    public StoredProjectToolVideo store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("A non-empty MP4 video is required");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new TrainingFileTooLargeException("Video exceeds the configured maximum file size");
        }
        String filename = sanitizeFilename(file.getOriginalFilename());
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".mp4")
                || !VIDEO_MIME_TYPE.equalsIgnoreCase(file.getContentType())) {
            throw new IllegalArgumentException("Video must be an MP4 file with MIME type video/mp4");
        }
        validateMp4Header(file);

        String key = "project-tools/videos/" + UUID.randomUUID() + ".mp4";
        try (InputStream input = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(VIDEO_MIME_TYPE)
                    .contentLength(file.getSize())
                    .serverSideEncryption(software.amazon.awssdk.services.s3.model.ServerSideEncryption.AES256)
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(input, file.getSize()));
        } catch (IOException | RuntimeException exception) {
            throw new TrainingFileStorageException("Unable to upload Project Tools video to S3", exception);
        }
        return new StoredProjectToolVideo(key, filename, file.getSize());
    }

    public String createReadUrl(String key, String filename) {
        validateKey(key);
        var request = GetObjectRequest.builder().bucket(bucketName).key(key)
                .responseContentType(VIDEO_MIME_TYPE)
                .responseContentDisposition("inline; filename=\"" + filename.replace("\"", "") + "\"")
                .build();
        var presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10))
                .getObjectRequest(request)
                .build();
        return presigner.presignGetObject(presignRequest).url().toExternalForm();
    }

    public void deleteQuietly(String key) {
        try {
            validateKey(key);
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(key).build());
        } catch (RuntimeException exception) {
            LOGGER.warn("Unable to clean up an unreferenced Project Tools video", exception);
        }
    }

    private void validateMp4Header(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            if (header.length < 8 || header[4] != 'f' || header[5] != 't' || header[6] != 'y' || header[7] != 'p') {
                throw new IllegalArgumentException("Uploaded video does not have a valid MP4 file signature");
            }
        } catch (IOException exception) {
            throw new TrainingFileStorageException("Unable to read uploaded Project Tools video", exception);
        }
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Original video filename is required");
        }
        String normalized = originalFilename.replace('\\', '/');
        String filename = normalized.substring(normalized.lastIndexOf('/') + 1)
                .replaceAll("[\\r\\n\\p{Cntrl}]", "_").trim();
        if (filename.isBlank() || filename.length() > 255) {
            throw new IllegalArgumentException("Video filename must be between 1 and 255 characters");
        }
        return filename;
    }

    private void validateKey(String key) {
        if (key == null || !key.matches("^project-tools/videos/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.mp4$")) {
            throw new TrainingFileStorageException("Invalid Project Tools video storage reference");
        }
    }
}
