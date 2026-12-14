package com.Ticket.TicketResolver.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void storesLoadsAndDeletesValidatedPdf() throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString());
        byte[] pdf = "%PDF-1.7\ncontent".getBytes();
        var stored = storage.store(new MockMultipartFile("file", "../support.pdf", "application/pdf", pdf));

        assertEquals("support.pdf", stored.originalName());
        assertEquals("application/pdf", stored.contentType());
        try (var input = storage.load(stored.storagePath()).getInputStream()) {
            assertArrayEquals(pdf, input.readAllBytes());
        }

        storage.delete(stored.storagePath());
        assertThrows(IOException.class, () -> storage.load(stored.storagePath()));
    }

    @Test
    void rejectsMisleadingExtensionAndOversizedUpload() throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString());
        assertThrows(IOException.class, () -> storage.store(
            new MockMultipartFile("file", "malware.pdf", "application/pdf", "not a pdf".getBytes())));
        assertThrows(IOException.class, () -> storage.store(
            new MockMultipartFile("file", "large.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1])));
    }

    @Test
    void supportsLegacyAbsolutePathsWithoutAllowingPathsOutsideStorageRoot() throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString());
        Path legacyFile = tempDir.resolve("legacy.pdf");
        byte[] pdf = "%PDF-1.7\nlegacy".getBytes();
        Files.write(legacyFile, pdf);

        try (var input = storage.load(legacyFile.toString()).getInputStream()) {
            assertArrayEquals(pdf, input.readAllBytes());
        }

        assertThrows(IOException.class, () -> storage.load(tempDir.getParent().resolve("outside.pdf").toString()));
    }
}
