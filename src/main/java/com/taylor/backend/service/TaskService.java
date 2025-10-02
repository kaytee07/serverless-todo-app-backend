package com.taylor.backend.service;

import com.taylor.backend.dto.TaskRequest;
import com.taylor.backend.exception.TaskNotFoundException;
import com.taylor.backend.exception.TaskSchedulingException;
import com.taylor.backend.model.Task;
import com.taylor.backend.repository.TaskRepository;
import com.taylor.backend.service.TaskService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class TaskService implements TaskServiceIn {
    private static final Logger logger = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository repository;
    private final SchedulerClient schedulerClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${expiry.lambda-arn}")
    private String expiryLambdaArn;

    @Value("${scheduler.role-arn}")
    private String schedulerRoleArn;

    public TaskService(TaskRepository taskRepository, SchedulerClient schedulerClient) {
        this.repository = taskRepository;
        this.schedulerClient = schedulerClient;
    }

    @Override
    public Task createTask(TaskRequest request, String userId) {
        String taskId = UUID.randomUUID().toString();
        String scheduleName = "task-expiry-" + taskId;

        Task task = new Task();
        task.setPk("USER#" + userId);
        task.setSk("TASK#" + taskId);
        task.setTaskId(taskId);
        task.setUserId(userId);
        task.setDescription(request.getDescription());
        task.setStatus("Pending");
        task.setDeadline(request.getDeadline() != null ? request.getDeadline() : Instant.now().getEpochSecond() + 300);
        task.setScheduleName(scheduleName);


        repository.save(task);


        try {
            scheduleExpiry(task, scheduleName);
            logger.info("Scheduled expiry for task: {}", taskId);
        } catch (Exception e) {
            logger.error("Failed to schedule expiry for task: {}", taskId, e);
            repository.delete(task);
            throw new TaskSchedulingException("Failed to schedule task expiry", e);
        }

        return task;
    }

    @Override
    public List<Task> getAllTasks(String userId) {
        return repository.findByUser(userId);
    }

    @Override
    public Task updateTask(String taskId, TaskRequest request, String userId) {
        Task task = repository.findById(userId, taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId + " for user: " + userId));

        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getDeadline() != null) {
            task.setDeadline(request.getDeadline());
        }
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }

        repository.save(task);
        logger.info("Updated task: {}", taskId);
        return task;
    }

    @Override
    public void deleteTask(String taskId, String userId) {
        Task task = repository.findById(userId, taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId + " for user: " + userId));

        task.setStatus("Deleted");
        repository.delete(task);
        logger.info("Marked task as deleted: {}", taskId);
    }

    private void scheduleExpiry(Task task, String scheduleName) throws JsonProcessingException {
        Map<String, String> input = new HashMap<>();
        input.put("pk", task.getPk());
        input.put("sk", task.getSk());

        String inputJson = objectMapper.writeValueAsString(input);

        Target target = Target.builder()
                .arn(expiryLambdaArn)      // 👈 injected via @Value
                .roleArn(schedulerRoleArn) // 👈 injected via @Value
                .input(inputJson)
                .build();

        String scheduleExpression = "at(" + DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                .withZone(ZoneId.of("UTC"))
                .format(Instant.ofEpochSecond(task.getDeadline())) + ")";

        CreateScheduleRequest request = CreateScheduleRequest.builder()
                .name(scheduleName)
                .scheduleExpression(scheduleExpression)
                .flexibleTimeWindow(FlexibleTimeWindow.builder()
                        .mode(FlexibleTimeWindowMode.OFF)
                        .build())
                .target(target)
                .state(ScheduleState.ENABLED)
                .build();

        schedulerClient.createSchedule(request);

        logger.info("Scheduling task with ARN: {}", expiryLambdaArn);
        logger.info("Schedule name: {}", scheduleName);
        logger.info("Schedule expression: {}", scheduleExpression);
    }

}
