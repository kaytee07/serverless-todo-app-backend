package com.taylor.backend.dto;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.taylor.backend.model.Task;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskResponse {

    private String taskId;
    private String userId;
    private String description;
    private String status;
    private Long deadline;
    private String deadlineFormatted;
    private Long timeRemaining;
    private Boolean isExpired;

    /**
     * Convert Task entity to TaskResponse DTO
     */
    public static TaskResponse fromTask(Task task) {
        if (task == null) {
            return null;
        }

        long currentTime = Instant.now().getEpochSecond();
        long timeRemaining = task.getDeadline() - currentTime;
        boolean isExpired = timeRemaining <= 0;

        return TaskResponse.builder()
                .taskId(task.getTaskId())
                .userId(task.getUserId())
                .description(task.getDescription())
                .status(task.getStatus())
                .deadline(task.getDeadline())
                .deadlineFormatted(Instant.ofEpochSecond(task.getDeadline()).toString())
                .timeRemaining(timeRemaining)
                .isExpired(isExpired)
                .build();
    }
}
