package com.taylor.backend.service;



import com.taylor.backend.model.Task;
import com.taylor.backend.dto.TaskRequest;

import java.util.List;

public interface TaskServiceIn {
    Task createTask(TaskRequest request, String userId);
    List<Task> getAllTasks(String userId);
    Task updateTask(String taskId, TaskRequest request, String userId);
    void deleteTask(String taskId, String userId);
}
