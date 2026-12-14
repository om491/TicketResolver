package com.Ticket.TicketResolver.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface FileStorageService {
    StoredFile store(MultipartFile file) throws IOException;
    Resource load(String storagePath) throws IOException;
    void delete(String storagePath) throws IOException;

    record StoredFile(String originalName, String storedName, String contentType, long size, String storagePath) {}
}
