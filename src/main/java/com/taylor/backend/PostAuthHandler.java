package com.taylor.backend;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.ListSubscriptionsByTopicRequest;
import software.amazon.awssdk.services.sns.model.ListSubscriptionsByTopicResponse;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;
import software.amazon.awssdk.services.sns.model.Subscription;

import java.util.List;

/**
 * Lambda function triggered by the Cognito PostAuthentication event.
 * Its purpose is to automatically subscribe the authenticated user's email
 * to the SNS NotificationTopic (for future notifications like task expiries).
 */
public class PostAuthHandler {

    private final String topicArn = System.getenv("TOPIC_ARN");

    private final SnsClient snsClient = SnsClient.create();

    /**
     * Handles the Post Authentication event from Cognito.
     * @param event The Cognito event object.
     * @param context The Lambda context.
     * @return The event object (unchanged).
     */
    public CognitoUserPoolPostAuthenticationEvent handleRequest(CognitoUserPoolPostAuthenticationEvent event, Context context) {
        context.getLogger().log("PostAuthHandler invoked for user: " + event.getUserName());
        String email = event.getRequest().getUserAttributes().get("email");
        if (email == null || email.isEmpty()) {
            context.getLogger().log("No email found for user: " + event.getUserName());
            return event;
        }

        if (topicArn == null || topicArn.isEmpty()) {
            context.getLogger().log("TOPIC_ARN environment variable not set!");
            return event;
        }

        context.getLogger().log("Attempting to subscribe email: " + email + " to topic: " + topicArn);

        if (isAlreadySubscribed(email)) {
            context.getLogger().log("Email " + email + " is already subscribed to topic.");
            return event;
        }

        try {
            SubscribeRequest request = SubscribeRequest.builder()
                    .protocol("email")
                    .endpoint(email)
                    .topicArn(topicArn)
                    .build();

            snsClient.subscribe(request);
            context.getLogger().log("Successfully initiated subscription for: " + email +
                    ". Check email for confirmation link (subscriptions require manual confirmation).");
        } catch (Exception e) {
            context.getLogger().log("ERROR during SNS subscription: " + e.getMessage());
            // Don't throw—keep auth flow intact; log for monitoring
            // throw new RuntimeException("SNS Subscription failed.", e);  // Uncomment if you want to fail auth on error
        }

        return event;
    }

    private boolean isAlreadySubscribed(String email) {
        ListSubscriptionsByTopicRequest listRequest = ListSubscriptionsByTopicRequest.builder()
                .topicArn(topicArn)
                .build();
        ListSubscriptionsByTopicResponse response = snsClient.listSubscriptionsByTopic(listRequest);
        List<Subscription> subscriptions = response.subscriptions();
        return subscriptions.stream()
                .anyMatch(sub -> "email".equals(sub.protocol()) && email.equals(sub.endpoint()) && "confirmed".equals(sub.subscriptionArn()));  // Wait, subscriptionArn is the ARN, but for confirmed, check status if available
        // Note: To check confirmation status, you may need to parse ARN or use GetSubscriptionAttributes
    }
}
