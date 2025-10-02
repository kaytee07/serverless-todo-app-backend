package com.taylor.backend.dto;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Request DTO for creating and updating tasks
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskRequest {

    @NotBlank(message = "Description is required")
    private String description;

    @Positive(message = "Deadline must be a positive timestamp")
    private Long deadline;

    @Pattern(
            regexp = "^(Pending|Completed|Expired|Deleted)$",
            message = "Status must be one of: Pending, Completed, Expired, Deleted"
    )
    private String status;
}
