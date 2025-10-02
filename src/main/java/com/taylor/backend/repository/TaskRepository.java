package com.taylor.backend.repository;
import com.taylor.backend.model.Task;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Repository
public class TaskRepository {
    private final DynamoDbTable<Task> table;

    public TaskRepository(DynamoDbEnhancedClient client) {
        String tableName = System.getenv("TABLE_NAME");
        if (tableName == null || tableName.isEmpty()) {
            tableName = "Tasks";
        }
        this.table = client.table(tableName, TableSchema.fromBean(Task.class));
        log.info("TaskRepository initialized with table: {}", tableName);
    }

    /**
     * Save or update a task
     */
    public void save(Task task) {
        log.debug("Saving task: userId={}, taskId={}", task.getUserId(), task.getTaskId());
        table.putItem(task);
    }

    /**
     * Find a task by userId and taskId
     */
    public Optional<Task> findById(String userId, String taskId) {
        log.debug("Finding task: userId={}, taskId={}", userId, taskId);
        Key key = Key.builder()
                .partitionValue("USER#" + userId)
                .sortValue("TASK#" + taskId)
                .build();
        Task task = table.getItem(key);
        return Optional.ofNullable(task);
    }

    /**
     * Find all tasks for a user
     */
    public List<Task> findByUser(String userId) {
        log.debug("Finding all tasks for userId={}", userId);
        QueryConditional query = QueryConditional.keyEqualTo(
                Key.builder().partitionValue("USER#" + userId).build()
        );
        return table.query(query).items().stream().collect(Collectors.toList());
    }

    /**
     * Find tasks by user and status
     */
    public List<Task> findByUserAndStatus(String userId, String status) {
        log.debug("Finding tasks for userId={} with status={}", userId, status);

        QueryConditional query = QueryConditional.keyEqualTo(
                Key.builder().partitionValue("USER#" + userId).build()
        );

        Map<String, AttributeValue> expressionValues = Map.of(
                ":status", AttributeValue.builder().s(status).build()
        );

        QueryEnhancedRequest request = QueryEnhancedRequest.builder()
                .queryConditional(query)
                .filterExpression(software.amazon.awssdk.enhanced.dynamodb.Expression.builder()
                        .expression("#status = :status")
                        .expressionNames(Map.of("#status", "status"))
                        .expressionValues(expressionValues)
                        .build())
                .build();

        return table.query(request).items().stream().collect(Collectors.toList());
    }

    /**
     * Find tasks by user with deadline before a timestamp
     */
    public List<Task> findByUserAndDeadlineBefore(String userId, long timestamp) {
        log.debug("Finding tasks for userId={} with deadline before {}", userId, timestamp);

        QueryConditional query = QueryConditional.keyEqualTo(
                Key.builder().partitionValue("USER#" + userId).build()
        );

        Map<String, AttributeValue> expressionValues = Map.of(
                ":deadline", AttributeValue.builder().n(String.valueOf(timestamp)).build()
        );

        QueryEnhancedRequest request = QueryEnhancedRequest.builder()
                .queryConditional(query)
                .filterExpression(software.amazon.awssdk.enhanced.dynamodb.Expression.builder()
                        .expression("deadline < :deadline")
                        .expressionValues(expressionValues)
                        .build())
                .build();

        return table.query(request).items().stream().collect(Collectors.toList());
    }

    /**
     * Find pending tasks for a user
     */
    public List<Task> findPendingTasksByUser(String userId) {
        return findByUserAndStatus(userId, "Pending");
    }

    /**
     * Find completed tasks for a user
     */
    public List<Task> findCompletedTasksByUser(String userId) {
        return findByUserAndStatus(userId, "Completed");
    }

    /**
     * Update task status
     */
    public void updateStatus(String userId, String taskId, String newStatus) {
        log.debug("Updating task status: userId={}, taskId={}, newStatus={}", userId, taskId, newStatus);
        Optional<Task> taskOpt = findById(userId, taskId);
        taskOpt.ifPresent(task -> {
            task.setStatus(newStatus);
            save(task);
        });
    }

    /**
     * Delete a task
     */
    public void delete(Task task) {
        log.debug("Deleting task: userId={}, taskId={}", task.getUserId(), task.getTaskId());
        table.deleteItem(task);
    }

    /**
     * Delete a task by userId and taskId
     */
    public void deleteById(String userId, String taskId) {
        log.debug("Deleting task by id: userId={}, taskId={}", userId, taskId);
        Key key = Key.builder()
                .partitionValue("USER#" + userId)
                .sortValue("TASK#" + taskId)
                .build();
        table.deleteItem(key);
    }

    /**
     * Check if a task exists
     */
    public boolean exists(String userId, String taskId) {
        return findById(userId, taskId).isPresent();
    }

    /**
     * Count all tasks for a user
     */
    public long countByUser(String userId) {
        log.debug("Counting tasks for userId={}", userId);
        return findByUser(userId).size();
    }
}