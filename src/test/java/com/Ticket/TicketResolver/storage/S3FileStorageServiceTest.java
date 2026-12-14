package com.Ticket.TicketResolver.storage;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class S3FileStorageServiceTest {
    @Test
    void uploadsDownloadsAndDeletesUsingOpaqueObjectKey() throws Exception {
        S3Client s3 = mock(S3Client.class);
        S3FileStorageService storage = new S3FileStorageService("bucket", s3);
        byte[] pdf = "%PDF-1.7\nsample".getBytes();
        var stored = storage.store(new MockMultipartFile("file", "support.pdf", "application/pdf", pdf));
        when(s3.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(
            ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), pdf));

        assertTrue(stored.storagePath().matches("[0-9a-fA-F-]{36}\\.pdf"));
        assertArrayEquals(pdf, storage.load(stored.storagePath()).getInputStream().readAllBytes());
        storage.delete(stored.storagePath());

        verify(s3).putObject(any(software.amazon.awssdk.services.s3.model.PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class));
        verify(s3).deleteObject(any(software.amazon.awssdk.services.s3.model.DeleteObjectRequest.class));
    }

    @Test
    void rejectsObjectKeysThatCouldEscapeTheBucketNamespace() throws Exception {
        S3FileStorageService storage = new S3FileStorageService("bucket", mock(S3Client.class));
        assertThrows(IOException.class, () -> storage.load("../outside.pdf"));
        assertThrows(IOException.class, () -> storage.delete("../outside.pdf"));
    }
}
