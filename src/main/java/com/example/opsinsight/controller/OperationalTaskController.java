
package com.example.opsinsight.controller;

import com.example.opsinsight.dto.TaskDTO;
import com.example.opsinsight.dto.TaskStatusUpdateDTO;
import com.example.opsinsight.entity.TaskStatusHistory;
import com.example.opsinsight.enums.TaskStatus;
import com.example.opsinsight.service.OperationalTaskService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "http://localhost:5173")
public class OperationalTaskController {

    private final OperationalTaskService taskService;

    public OperationalTaskController(
            OperationalTaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskDTO> createTask(
            @RequestBody TaskDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.createTask(dto));
    }

    @GetMapping
    public ResponseEntity<List<TaskDTO>> getAllTasks() {

        return ResponseEntity.ok(taskService.getAllTasks());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskDTO> getTaskById(
            @PathVariable Long id) {

        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    @GetMapping("/department/{departmentId}")
    public ResponseEntity<List<TaskDTO>> getTasksByDepartment(
            @PathVariable Long departmentId) {

        return ResponseEntity.ok(
                taskService.getTasksByDepartment(departmentId));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<TaskDTO>> getTasksByEmployee(
            @PathVariable Long employeeId) {

        return ResponseEntity.ok(
                taskService.getTasksByEmployee(employeeId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<TaskDTO>> getTasksByStatus(
            @PathVariable TaskStatus status) {

        return ResponseEntity.ok(
                taskService.getTasksByStatus(status));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskDTO> updateTask(
            @PathVariable Long id,
            @RequestBody TaskDTO dto) {

        return ResponseEntity.ok(
                taskService.updateTask(id, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TaskDTO> updateTaskStatus(
            @PathVariable Long id,
            @RequestBody TaskStatusUpdateDTO dto) {

        return ResponseEntity.ok(
                taskService.updateTaskStatus(id, dto));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<Map<String, Object>>> getTaskHistory(
            @PathVariable Long id) {

        List<Map<String, Object>> history =
                taskService.getTaskHistory(id)
                        .stream()
                        .map(record -> Map.<String, Object>of(
                                "id", record.getId(),
                                "taskId", record.getTask().getId(),
                                "previousStatus",
                                record.getPreviousStatus() == null
                                        ? "" : record.getPreviousStatus().name(),
                                "newStatus", record.getNewStatus().name(),
                                "changedAt", record.getChangedAt(),
                                "remarks", record.getRemarks() == null
                                        ? "" : record.getRemarks()
                        ))
                        .toList();

        return ResponseEntity.ok(history);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id) {

        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
