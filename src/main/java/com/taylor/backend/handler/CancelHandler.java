package com.taylor.backend.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.DeleteScheduleRequest;

public class CancelHandler {
    public void handleRequest(SQSEvent event, Context context) {
        SchedulerClient scheduler = SchedulerClient.create();
        for (SQSEvent.SQSMessage msg : event.getRecords()) {
            String scheduleName = msg.getBody();
            DeleteScheduleRequest delete = DeleteScheduleRequest.builder()
                    .name(scheduleName)
                    .build();
            scheduler.deleteSchedule(delete);
        }
    }
}
