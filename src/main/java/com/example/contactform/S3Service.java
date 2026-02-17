package com.example.contactform;

import org.apache.commons.fileupload.FileItem;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

public class S3Service {
    private final S3Client s3Client = S3Client.builder().build();
    private final String bucketName = "contact-form-stack-submissionsbucket-zicqtkdzsnci";

    public String uploadFile(String submissionId, FileItem fileItem) {
        String fileName = fileItem.getName();
        // Sanitize file name for security
        fileName = fileName.replaceAll("[^a-zA-Z0-9._-]", "");
        String key = "submissions/" + submissionId + "/" + fileName;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(fileItem.getContentType())
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(fileItem.get()));
        return key;
    }
}