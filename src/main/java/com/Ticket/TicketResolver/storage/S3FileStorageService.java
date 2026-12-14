package com.Ticket.TicketResolver.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import jakarta.annotation.PreDestroy;

import java.io.IOException;
import java.net.URI;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {
    private final S3Client s3;
    private final String bucket;
    private final String serverSideEncryption;

    public S3FileStorageService(
        @Value("${app.storage.s3.bucket:}") String bucket,
        @Value("${app.storage.s3.region:us-east-1}") String region,
        @Value("${app.storage.s3.endpoint:}") String endpoint,
        @Value("${app.storage.s3.server-side-encryption:AES256}") String serverSideEncryption) {
        this(bucket, buildClient(region, endpoint), serverSideEncryption);
    }

    S3FileStorageService(String bucket, S3Client s3) {
        this(bucket, s3, "AES256");
    }

    S3FileStorageService(String bucket, S3Client s3, String serverSideEncryption) {
        if (bucket.isBlank()) throw new IllegalStateException("APP_S3_BUCKET is required when APP_STORAGE_PROVIDER=s3");
        this.bucket = bucket;
        this.s3 = s3;
        this.serverSideEncryption = serverSideEncryption;
    }

    private static S3Client buildClient(String region, String endpoint) {
        var builder = S3Client.builder()
            .region(Region.of(region))
            .credentialsProvider(DefaultCredentialsProvider.create());
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        return builder.build();
    }

    @Override
    public StoredFile store(MultipartFile file) throws IOException {
        String originalName = LocalFileStorageService.validatedName(file);
        String extension = LocalFileStorageService.extensionOf(originalName);
        LocalFileStorageService.validateContent(file, extension);
        String contentType = LocalFileStorageService.contentType(extension);
        String key = UUID.randomUUID() + extension;
        var putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();
        if (serverSideEncryption != null && !serverSideEncryption.isBlank()) {
            putRequest = putRequest.toBuilder().serverSideEncryption(serverSideEncryption).build();
        }
        s3.putObject(putRequest,
            RequestBody.fromBytes(file.getBytes()));
        return new StoredFile(originalName, key, contentType, file.getSize(), key);
    }

    @Override
    public Resource load(String storagePath) throws IOException {
        if (!storagePath.matches("[0-9a-fA-F-]{36}\\.(pdf|png|jpg|jpeg|docx)"))
            throw new IOException("Invalid attachment reference");
        try {
            byte[] data = s3.getObjectAsBytes(GetObjectRequest.builder()
                .bucket(bucket).key(storagePath).build()).asByteArray();
            return new ByteArrayResource(data);
        } catch (RuntimeException ex) {
            throw new IOException("Attachment is not available", ex);
        }
    }

    @Override
    public void delete(String storagePath) throws IOException {
        if (!storagePath.matches("[0-9a-fA-F-]{36}\\.(pdf|png|jpg|jpeg|docx)"))
            throw new IOException("Invalid attachment reference");
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(storagePath).build());
        } catch (RuntimeException ex) {
            throw new IOException("Unable to delete attachment", ex);
        }
    }

    @PreDestroy
    void close() { s3.close(); }
}
