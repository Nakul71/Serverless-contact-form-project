package com.example.contactform;
//...
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.RequestContext;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.fileupload.servlet.ServletFileUpload;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.*;

public class Handler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbService dynamoDbService = new DynamoDbService();
    private final S3Service s3Service = new S3Service();
    private final SesService sesService = new SesService();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent request, Context context) {
        System.out.println("Received new form submission.");

        try {
            byte[] body = Base64.getDecoder().decode(request.getBody());
            InputStream inputStream = new ByteArrayInputStream(body);

            // <<< THE FINAL FIX IS HERE vvv
            // This is the simplified and correct implementation for the library version we are using.
            RequestContext requestContext = new RequestContext() {
                @Override
                public String getCharacterEncoding() {
                    return "UTF-8";
                }

                @Override
                public String getContentType() {
                    return request.getHeaders().get("content-type");
                }

                @Override
                public int getContentLength() {
                    return body.length;
                }

                @Override
                public InputStream getInputStream() {
                    return inputStream;
                }
            };
            // <<< THE FIX IS UP THERE ^^^

            ServletFileUpload upload = new ServletFileUpload(new DiskFileItemFactory());
            List<FileItem> items = upload.parseRequest(requestContext);

            String name = null, email = null, message = null;
            FileItem fileItem = null;

            for (FileItem item : items) {
                if (item.isFormField()) {
                    switch (item.getFieldName()) {
                        case "name": name = item.getString(); break;
                        case "email": email = item.getString(); break;
                        case "message": message = item.getString(); break;
                    }
                } else {
                    fileItem = item;
                }
            }

            if (name == null || name.trim().isEmpty() || email == null || email.trim().isEmpty() || message == null || message.trim().isEmpty()) {
                System.err.println("Validation failed: Missing required fields.");
                return createResponse(400, "{\"error\":\"Name, email, and message are required.\"}");
            }
            if (!email.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$")) {
                System.err.println("Validation failed: Invalid email format.");
                return createResponse(400, "{\"error\":\"Please provide a valid email address.\"}");
            }

            String submissionId = UUID.randomUUID().toString();
            String timestamp = Instant.now().toString();
            String fileKey = null;

            if (fileItem != null && fileItem.getSize() > 0) {
                System.out.println("File detected. Uploading to S3...");
                fileKey = s3Service.uploadFile(submissionId, fileItem);
                System.out.println("File uploaded successfully to key: " + fileKey);
            }

            System.out.println("Storing metadata in DynamoDB...");
            dynamoDbService.saveSubmission(submissionId, name, email, message, timestamp, fileKey);
            System.out.println("Metadata stored successfully.");

            System.out.println("Sending email notifications...");
            sesService.sendAdminNotification(name, email, message, fileKey);
            sesService.sendUserConfirmation(name, email);
            System.out.println("Emails sent successfully.");

            return createResponse(200, "{\"message\":\"Form submitted successfully!\", \"submissionId\":\"" + submissionId + "\"}");

        } catch (Exception e) {
            System.err.println("An unexpected error occurred: " + e.getMessage());
            e.printStackTrace();
            return createResponse(500, "{\"error\":\"An internal server error occurred.\"}");
        }
    }

    private APIGatewayProxyResponseEvent createResponse(int statusCode, String body) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        response.setBody(body);
        response.setHeaders(Map.of(
                "Content-Type", "application/json",
                "Access-Control-Allow-Origin", "*",
                "Access-Control-Allow-Methods", "POST, OPTIONS"
        ));
        return response;
    }
}