package com.taylor.backend.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.util.Map;

public class StreamProcessor {
    private final String queueUrl = System.getenv("QUEUE_URL");

    public void handleRequest(DynamodbEvent event, Context context) {
        SqsClient sqs = SqsClient.create();
        for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
            if ("MODIFY".equals(record.getEventName())) {
                Map<String, AttributeValue> oldImage = record.getDynamodb().getOldImage();
                Map<String, AttributeValue> newImage = record.getDynamodb().getNewImage();

                String oldStatus = oldImage.get("Status").getS();
                String newStatus = newImage.get("Status").getS();

                if ("Pending".equals(oldStatus) && ("Completed".equals(newStatus) || "Deleted".equals(newStatus))) {
                    String scheduleName = newImage.get("ScheduleName").getS();  // Assuming stored

                    SendMessageRequest msg = SendMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .messageBody(scheduleName)
                            .messageGroupId("expiry-cancel")  // For FIFO
                            .build();
                    sqs.sendMessage(msg);
                }
            }
        }
    }
}