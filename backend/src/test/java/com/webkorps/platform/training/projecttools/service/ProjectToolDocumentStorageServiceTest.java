package com.webkorps.platform.training.projecttools.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import com.webkorps.platform.common.exception.TrainingFileStorageException;
import com.webkorps.platform.common.exception.TrainingFileTooLargeException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectToolDocumentStorageServiceTest {
    @Mock private S3Client s3Client;
    @Mock private S3Presigner presigner;

    @Test
    void storesValidatedPdfUnderProjectToolsDocumentsPrefix() {
        ProjectToolDocumentStorageService storage = new ProjectToolDocumentStorageService(
                s3Client, presigner, "test-bucket", DataSize.ofMegabytes(10));
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 sample".getBytes());
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());

        StoredProjectToolDocument stored = storage.store(pdf);

        assertEquals("guide.pdf", stored.originalFilename());
        assertEquals(pdf.getSize(), stored.sizeBytes());
        assertTrue(stored.storageKey().matches("^project-tools/documents/[0-9a-fA-F-]{36}\\.pdf$"));
        ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(request.capture(), any(RequestBody.class));
        assertEquals("test-bucket", request.getValue().bucket());
        assertEquals(stored.storageKey(), request.getValue().key());
        assertEquals("application/pdf", request.getValue().contentType());
    }

    @Test
    void rejectsEmptyAndNonPdfFilesBeforeS3() {
        ProjectToolDocumentStorageService storage = new ProjectToolDocumentStorageService(
                s3Client, presigner, "test-bucket", DataSize.ofMegabytes(10));

        assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0])));
        assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("file", "guide.txt", "text/plain", "not a pdf".getBytes())));
        assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("file", "bad.pdf", "application/pdf", "not a pdf".getBytes())));

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void rejectsPdfAboveConfiguredSizeBeforeS3() {
        ProjectToolDocumentStorageService storage = new ProjectToolDocumentStorageService(
                s3Client, presigner, "test-bucket", DataSize.ofBytes(8));
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 content".getBytes());

        assertThrows(TrainingFileTooLargeException.class, () -> storage.store(pdf));
        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void reportsS3PutFailureWithoutReturningStoredMetadata() {
        ProjectToolDocumentStorageService storage = new ProjectToolDocumentStorageService(
                s3Client, presigner, "test-bucket", DataSize.ofMegabytes(10));
        MockMultipartFile pdf = new MockMultipartFile("file", "guide.pdf", "application/pdf", "%PDF-1.7 content".getBytes());
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(software.amazon.awssdk.services.s3.model.S3Exception.builder().message("mock failure").statusCode(503).build());

        assertThrows(TrainingFileStorageException.class, () -> storage.store(pdf));
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void wrapsPresignerCredentialFailureForDocumentListing() {
        ProjectToolDocumentStorageService storage = new ProjectToolDocumentStorageService(
                s3Client, presigner, "test-bucket", DataSize.ofMegabytes(10));
        when(presigner.presignGetObject(any(GetObjectPresignRequest.class)))
                .thenThrow(software.amazon.awssdk.core.exception.SdkClientException.create("mock credentials unavailable"));

        assertThrows(TrainingFileStorageException.class, () -> storage.createReadUrl(
                "project-tools/documents/17ac1682-851d-43e8-a624-a5c9ec33dc74.pdf", "guide.pdf"));
    }
}
