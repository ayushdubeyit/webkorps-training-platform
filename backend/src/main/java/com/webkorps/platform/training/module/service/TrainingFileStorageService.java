
package com.webkorps.platform.training.module.service;

import com.webkorps.platform.common.exception.InvalidTrainingFileException;
import com.webkorps.platform.common.exception.ResourceNotFoundException;
import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.common.exception.TrainingFileTooLargeException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class TrainingFileStorageService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(TrainingFileStorageService.class);

    private static final String PDF_MIME_TYPE = "application/pdf";
    private static final int PDF_HEADER_SEARCH_BYTES = 1024;

    private final S3Client s3Client;
    private final String bucketName;
    private final long maxFileSizeBytes;

    public TrainingFileStorageService(
            S3Client s3Client,
            @Value("${aws.s3.bucket-name}") String bucketName,
            @Value("${app.training.file-storage.max-file-size:10MB}")
            DataSize maxFileSize) {

        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.maxFileSizeBytes = maxFileSize.toBytes();
    }

    @PostConstruct
    void initialize() {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("S3 bucket name is required");
        }
    }

    public StoredTrainingFile store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidTrainingFileException(
                    "A non-empty PDF file is required");
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw tooLarge();
        }

        String originalFilename =
                sanitizeFilename(file.getOriginalFilename());

        if (!originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new InvalidTrainingFileException(
                    "File extension must be .pdf");
        }

        if (!PDF_MIME_TYPE.equalsIgnoreCase(file.getContentType())) {
            throw new InvalidTrainingFileException(
                    "File MIME type must be application/pdf");
        }

        validatePdfHeader(file);

        String storageKey =
                "training-pdfs/" + UUID.randomUUID() + ".pdf";

        MessageDigest digest = sha256Digest();
        long bytesWritten = 0;
        byte[] fileBytes;

        try (InputStream input = file.getInputStream()) {

            fileBytes = input.readAllBytes();

            bytesWritten = fileBytes.length;

            if (bytesWritten > maxFileSizeBytes) {
                throw tooLarge();
            }

            digest.update(fileBytes);

        } catch (TrainingFileTooLargeException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new TrainingFileStorageException(
                    "Unable to read uploaded training PDF", exception);
        }

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(storageKey)
                    .contentType(PDF_MIME_TYPE)
                    .contentLength(bytesWritten)
                    .serverSideEncryption(
                            software.amazon.awssdk.services.s3.model.ServerSideEncryption.AES256)
                    .build();

            s3Client.putObject(
                    request,
                    RequestBody.fromBytes(fileBytes));

        } catch (RuntimeException exception) {
            throw new TrainingFileStorageException(
                    "Unable to upload training PDF to S3", exception);
        }

        return new StoredTrainingFile(
                storageKey,
                originalFilename,
                bytesWritten,
                HexFormat.of().formatHex(digest.digest()));
    }

    public Resource loadAsResource(String storageKey) {

        validateStorageKey(storageKey);

        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(storageKey)
                    .build();

            ResponseBytes<GetObjectResponse> response =
                    s3Client.getObjectAsBytes(request);

            return new ByteArrayResource(response.asByteArray());

        } catch (NoSuchKeyException exception) {
            throw new ResourceNotFoundException(
                    "Training PDF file was not found");
        } catch (RuntimeException exception) {
            throw new TrainingFileStorageException(
                    "Unable to download training PDF from S3", exception);
        }
    }

    public void deleteQuietly(String storageKey) {

        try {
            validateStorageKey(storageKey);

            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(storageKey)
                    .build();

            s3Client.deleteObject(request);

        } catch (RuntimeException exception) {
            LOGGER.warn(
                    "Unable to clean up an unreferenced training PDF",
                    exception);
        }
    }

    private String sanitizeFilename(String originalFilename) {

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new InvalidTrainingFileException(
                    "Original PDF filename is required");
        }

        String normalizedSeparators =
                originalFilename.replace('\\', '/');

        String filename = normalizedSeparators.substring(
                        normalizedSeparators.lastIndexOf('/') + 1)
                .replaceAll("[\\r\\n\\p{Cntrl}]", "_")
                .trim();

        if (filename.isBlank()
                || filename.equals(".")
                || filename.equals("..")) {
            throw new InvalidTrainingFileException(
                    "Original PDF filename is invalid");
        }

        if (filename.length() > 255) {
            throw new InvalidTrainingFileException(
                    "Filename must be at most 255 characters");
        }

        return filename;
    }

    private void validatePdfHeader(MultipartFile file) {

        try (InputStream input = file.getInputStream()) {

            byte[] prefix = input.readNBytes(PDF_HEADER_SEARCH_BYTES);

            for (int i = 0; i <= prefix.length - 5; i++) {

                if (prefix[i] == '%'
                        && prefix[i + 1] == 'P'
                        && prefix[i + 2] == 'D'
                        && prefix[i + 3] == 'F'
                        && prefix[i + 4] == '-') {
                    return;
                }
            }

        } catch (IOException exception) {
            throw new TrainingFileStorageException(
                    "Unable to read uploaded training PDF", exception);
        }

        throw new InvalidTrainingFileException(
                "Uploaded file does not have a valid PDF header");
    }

    private void validateStorageKey(String storageKey) {

        if (storageKey == null
                || !storageKey.matches(
                "^training-pdfs/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{12}\\.pdf$")) {

            throw new TrainingFileStorageException(
                    "Invalid stored training file reference");
        }
    }

    private MessageDigest sha256Digest() {

        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", exception);
        }
    }

    private TrainingFileTooLargeException tooLarge() {
        return new TrainingFileTooLargeException(
                "PDF exceeds the configured maximum file size");
    }
}
