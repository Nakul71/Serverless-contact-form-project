package com.example.contactform;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import java.util.HashMap;
import java.util.Map;

public class DynamoDbService {
    private final DynamoDbClient dynamoDbClient = DynamoDbClient.builder().build();
    private final String tableName = "ContactFormSubmissions"; // Hardcoded fix

    public void saveSubmission(String id, String name, String email, String message, String timestamp, String fileKey) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("submissionId", AttributeValue.builder().s(id).build());
        item.put("name", AttributeValue.builder().s(name).build());
        item.put("email", AttributeValue.builder().s(email).build());
        item.put("message", AttributeValue.builder().s(message).build());
        item.put("timestamp", AttributeValue.builder().s(timestamp).build());
        if (fileKey != null) {
            item.put("s3FileKey", AttributeValue.builder().s(fileKey).build());
        }

        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build();

        dynamoDbClient.putItem(request);
    }
}