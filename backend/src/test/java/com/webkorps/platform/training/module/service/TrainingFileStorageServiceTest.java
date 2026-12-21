
package com.webkorps.platform.training.module.service;

import com.webkorps.platform.common.exception.InvalidTrainingFileException;
import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.common.exception.TrainingFileTooLargeException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TrainingFileStorageServiceTest {

    private S3Client s3Client;

    private TrainingFileStorageService storageService;

    @BeforeEach
    void initializeStorage() {
        s3Client = mock(S3Client.class);

        storageService = new TrainingFileStorageService(
                s3Client,
                "test-bucket",
                DataSize.ofBytes(1024));
    }

    @Test
    void storesPdfWithGeneratedKeyAndOnlySafeOriginalBasename() throws Exception {

        MockMultipartFile file = pdf("../../private/guide.pdf", validPdf(32));

        StoredTrainingFile stored = storageService.store(file);

        assertEquals("guide.pdf", stored.originalFilename());

        assertTrue(stored.storageKey().matches(
                "^training-pdfs/[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.pdf$"));

        assertNotNull(stored.sha256());
        verify(s3Client).putObject(
                argThat((PutObjectRequest request) ->
                        request.bucket().equals("test-bucket")
                                && request.key().equals(stored.storageKey())
                                && request.contentType().equals("application/pdf")
                ),
                any(RequestBody.class)
        );

        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(
                        GetObjectResponse.builder().build(),
                        validPdf(32)));

        Resource resource = storageService.loadAsResource(stored.storageKey());

        assertTrue(resource.exists());
        assertEquals(32, resource.contentLength());

        verify(s3Client).getObjectAsBytes(
                (GetObjectRequest) argThat(
                        (GetObjectRequest request) ->
                                request.bucket().equals("test-bucket")
                                        && request.key().equals(stored.storageKey())
                )
        );
    }

    @Test
    void rejectsIncorrectExtensionMimeTypeAndPdfSignature() {

        assertThrows(InvalidTrainingFileException.class,
                () -> storageService.store(new MockMultipartFile(
                        "file", "guide.txt", "application/pdf", validPdf(20))));

        assertThrows(InvalidTrainingFileException.class,
                () -> storageService.store(new MockMultipartFile(
                        "file", "guide.pdf", "text/plain", validPdf(20))));

        assertThrows(InvalidTrainingFileException.class,
                () -> storageService.store(new MockMultipartFile(
                        "file", "guide.pdf", "application/pdf",
                        "not a PDF".getBytes())));
    }

    @Test
    void rejectsFilesAboveConfiguredLimit() {

        assertThrows(TrainingFileTooLargeException.class,
                () -> storageService.store(pdf("large.pdf", validPdf(2048))));
    }

    @Test
    void storedKeyCannotBeUsedForPathTraversal() {

        assertThrows(TrainingFileStorageException.class,
                () -> storageService.loadAsResource(
                        "../../application.properties"));
    }

    private MockMultipartFile pdf(String name, byte[] bytes) {
        return new MockMultipartFile(
                "file", name, "application/pdf", bytes);
    }

    private byte[] validPdf(int length) {
        byte[] content = new byte[length];
        byte[] header = "%PDF-1.7\n".getBytes();

        System.arraycopy(header, 0, content, 0, header.length);

        return content;
    }
}
