package com.taylor.backend.controller;
import com.taylor.backend.dto.TaskRequest;
import com.taylor.backend.model.Task;
import com.taylor.backend.service.TaskService;
import com.taylor.backend.util.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // ADD THESE OPTIONS METHODS FOR CORS PREFLIGHT
    @RequestMapping(method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> optionsForTasks() {
        return ResponseEntity.ok()
                .header("Access-Control-Allow-Origin", "https://main.d3vu6003i8l5a3.amplifyapp.com")
                .header("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS")
                .header("Access-Control-Allow-Headers", "Content-Type,X-Amz-Date,Authorization,X-Api-Key,X-Amz-Security-Token,X-Amz-User-Agent")
                .header("Access-Control-Allow-Credentials", "true")
                .header("Access-Control-Max-Age", "3600")
                .build();
    }

    @RequestMapping(value = "/{taskId}", method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> optionsForTaskById() {
        return ResponseEntity.ok()
                .header("Access-Control-Allow-Origin", "https://main.d3vu6003i8l5a3.amplifyapp.com")
                .header("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS")
                .header("Access-Control-Allow-Headers", "Content-Type,X-Amz-Date,Authorization,X-Api-Key,X-Amz-Security-Token,X-Amz-User-Agent")
                .header("Access-Control-Allow-Credentials", "true")
                .header("Access-Control-Max-Age", "3600")
                .build();
    }

    // Your existing methods...
    @PostMapping
    public ResponseEntity<ApiResponse<Task>> create(@RequestBody TaskRequest request, Authentication authentication) {
        String userId = getUserIdFromAuth(authentication);
        Task task = taskService.createTask(request, userId);
        return ResponseEntity.ok(ApiResponse.success("Task created successfully", task));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Task>>> getAll(Authentication authentication) {
        String userId = getUserIdFromAuth(authentication);
        List<Task> tasks = taskService.getAllTasks(userId);
        return ResponseEntity.ok(ApiResponse.success("Tasks fetched successfully", tasks));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Task>> update(
            @PathVariable String taskId,
            @RequestBody TaskRequest request,
            Authentication authentication
    ) {
        String userId = getUserIdFromAuth(authentication);
        Task updated = taskService.updateTask(taskId, request, userId);

        if (updated != null) {
            return ResponseEntity.ok(ApiResponse.success("Task updated successfully", updated));
        } else {
            return ResponseEntity.status(404).body(ApiResponse.error("Task not found"));
        }
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable("taskId") String taskId, Authentication authentication) {
        String userId = getUserIdFromAuth(authentication);
        taskService.deleteTask(taskId, userId);
        return ResponseEntity.ok(ApiResponse.success("Task deleted successfully", null));
    }

    private String getUserIdFromAuth(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return jwt.getClaimAsString("sub");
    }
}
