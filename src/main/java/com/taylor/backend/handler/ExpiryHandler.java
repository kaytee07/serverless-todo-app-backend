package com.taylor.backend.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.util.HashMap;
import java.util.Map;

// Input is Map with task details from scheduler
public class ExpiryHandler implements RequestHandler<Map<String, String>, Void> {
    private final String tableName = System.getenv("TABLE_NAME");
    private final String topicArn = System.getenv("TOPIC_ARN");

    @Override
    public Void handleRequest(Map<String, String> input, Context context) {
        String pk = input.get("pk");
        String sk = input.get("sk");

        DynamoDbClient ddb = DynamoDbClient.create();

        // Check if still Pending
        Map<String, AttributeValue> key = new HashMap<>();
        key.put("PK", AttributeValue.builder().s(pk).build());
        key.put("SK", AttributeValue.builder().s(sk).build());

        GetItemRequest getRequest = GetItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .projectionExpression("Status, UserId, Description")
                .build();

        Map<String, AttributeValue> item = ddb.getItem(getRequest).item();
        if (item != null && "Pending".equals(item.get("Status").s())) {
            // Update to Expired
            Map<String, AttributeValue> updates = new HashMap<>();
            updates.put(":expired", AttributeValue.builder().s("Expired").build());

            UpdateItemRequest updateRequest = UpdateItemRequest.builder()
                    .tableName(tableName)
                    .key(key)
                    .updateExpression("SET Status = :expired")
                    .expressionAttributeValues(updates)
                    .build();
            ddb.updateItem(updateRequest);

            // Notify via SNS (publish to topic, subscribers get email)
            String email = item.get("UserId").s();  // Assuming UserId is email, or fetch email somehow; but since subscribed by email
            SnsClient sns = SnsClient.create();
            PublishRequest publish = PublishRequest.builder()
                    .topicArn(topicArn)
                    .message("Task expired: " + item.get("Description").s())
                    .subject("Task Expired")
                    .build();
            sns.publish(publish);
        }

        return null;
    }
}