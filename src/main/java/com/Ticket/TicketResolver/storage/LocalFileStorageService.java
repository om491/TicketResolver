package com.Ticket.TicketResolver.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {
    private static final Set<String> ALLOWED = Set.of(".pdf", ".png", ".jpg", ".jpeg", ".docx");
    private final Path root;

    public LocalFileStorageService(@Value("${app.storage.local-path:./uploads}") String path) throws IOException {
        this.root = Paths.get(path).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    @Override
    public StoredFile store(MultipartFile file) throws IOException {
        String original = validatedName(file);
        String extension = extensionOf(original);
        validateContent(file, extension);
        String stored = UUID.randomUUID() + extension;
        Path destination = root.resolve(stored).normalize();
        if (!destination.startsWith(root)) throw new IOException("Invalid attachment path");
        Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        return new StoredFile(original, stored, contentType(extension), file.getSize(), stored);
    }

    @Override
    public Resource load(String storagePath) throws IOException {
        try {
            Path safe = resolve(storagePath);
            Resource resource = new UrlResource(safe.toUri());
            if (!resource.exists() || !resource.isReadable()) throw new IOException("Attachment is not available");
            return resource;
        } catch (Exception ex) {
            if (ex instanceof IOException io) throw io;
            throw new IOException("Unable to read attachment", ex);
        }
    }

    @Override
    public void delete(String storagePath) throws IOException {
        Path safe = resolve(storagePath);
        Files.deleteIfExists(safe);
    }

    private Path resolve(String storagePath) throws IOException {
        try {
            Path provided = Paths.get(storagePath);
            Path safe = (provided.isAbsolute() ? provided : root.resolve(provided)).toAbsolutePath().normalize();
            if (!safe.startsWith(root) || safe.equals(root)) throw new IOException("Invalid storage path");
            return safe;
        } catch (InvalidPathException ex) {
            throw new IOException("Invalid storage path", ex);
        }
    }

    static String validatedName(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) throw new IOException("The uploaded file is empty");
        if (file.getSize() > 10 * 1024 * 1024) throw new IOException("Attachment exceeds 10 MB");
        String original = Paths.get(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename())
            .getFileName().toString().replaceAll("[\\p{Cntrl}]", "");
        if (original.isBlank() || original.length() > 255) throw new IOException("Invalid attachment filename");
        String extension = extensionOf(original);
        if (!ALLOWED.contains(extension)) throw new IOException("Unsupported attachment type");
        return original;
    }

    static String extensionOf(String name) throws IOException {
        String lower = name.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        if (dot < 0) throw new IOException("Attachment must have a supported file extension");
        return lower.substring(dot);
    }

    static void validateContent(MultipartFile file, String extension) throws IOException {
        String declared = file.getContentType();
        String expected = contentType(extension);
        if (declared != null && !declared.isBlank() && !declared.equalsIgnoreCase("application/octet-stream")
            && !declared.equalsIgnoreCase(expected)) {
            throw new IOException("Attachment content type does not match its file extension");
        }
        byte[] header = new byte[8];
        int count;
        try (InputStream input = file.getInputStream()) {
            count = input.read(header);
        }
        boolean matches = switch (extension) {
            case ".pdf" -> count >= 5 && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F' && header[4] == '-';
            case ".png" -> count >= 8 && (header[0] & 0xff) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G';
            case ".jpg", ".jpeg" -> count >= 3 && (header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff;
            case ".docx" -> count >= 4 && header[0] == 'P' && header[1] == 'K' && header[2] == 3 && header[3] == 4;
            default -> false;
        };
        if (!matches) throw new IOException("Attachment content is invalid for its file type");
    }

    static String contentType(String extension) {
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".png" -> "image/png";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> "application/octet-stream";
        };
    }
}
