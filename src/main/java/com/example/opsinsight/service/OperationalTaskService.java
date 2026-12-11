
package com.example.opsinsight.service;

import com.example.opsinsight.dto.TaskDTO;
import com.example.opsinsight.dto.TaskStatusUpdateDTO;
import com.example.opsinsight.entity.Department;
import com.example.opsinsight.entity.Employee;
import com.example.opsinsight.entity.OperationalTask;
import com.example.opsinsight.entity.TaskStatusHistory;
import com.example.opsinsight.enums.TaskPriority;
import com.example.opsinsight.enums.TaskStatus;
import com.example.opsinsight.exception.ResourceNotFoundException;
import com.example.opsinsight.repository.DepartmentRepository;
import com.example.opsinsight.repository.EmployeeRepository;
import com.example.opsinsight.repository.OperationalTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OperationalTaskService {

    private final OperationalTaskRepository taskRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final TaskStatusHistoryService historyService;

    public OperationalTaskService(
            OperationalTaskRepository taskRepository,
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            TaskStatusHistoryService historyService) {

        this.taskRepository = taskRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.historyService = historyService;
    }

    private TaskDTO convertToDTO(OperationalTask task) {

        TaskDTO dto = new TaskDTO();

        dto.setId(task.getId());
        dto.setTitle(task.getTitle());
        dto.setDescription(task.getDescription());
        dto.setPriority(task.getPriority());
        dto.setStatus(task.getStatus());
        dto.setDueDate(task.getDueDate());
        dto.setCreatedAt(task.getCreatedAt());
        dto.setCompletedAt(task.getCompletedAt());
        dto.setEstimatedHours(task.getEstimatedHours());

        dto.setDepartmentId(task.getDepartment().getId());
        dto.setDepartmentName(task.getDepartment().getName());

        if (task.getAssignedEmployee() != null) {
            dto.setAssignedEmployeeId(
                    task.getAssignedEmployee().getId());
            dto.setAssignedEmployeeName(
                    task.getAssignedEmployee().getName());
        }

        return dto;
    }

    @Transactional
    public TaskDTO createTask(TaskDTO dto) {

        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Task title is required.");
        }

        if (dto.getDepartmentId() == null) {
            throw new IllegalArgumentException(
                    "Department ID is required.");
        }

        if (dto.getDueDate() == null) {
            throw new IllegalArgumentException(
                    "Task due date is required.");
        }

        if (dto.getDueDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Due date cannot be in the past.");
        }

        if (dto.getEstimatedHours() == null
                || dto.getEstimatedHours() <= 0) {
            throw new IllegalArgumentException(
                    "Estimated hours must be greater than zero.");
        }

        Department department = departmentRepository
                .findById(dto.getDepartmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found."));

        if (!Boolean.TRUE.equals(department.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot create tasks for an inactive department.");
        }

        OperationalTask task = new OperationalTask();

        task.setTitle(dto.getTitle().trim());
        task.setDescription(dto.getDescription());
        task.setPriority(dto.getPriority() == null
                ? TaskPriority.MEDIUM : dto.getPriority());
        task.setStatus(TaskStatus.PENDING);
        task.setDueDate(dto.getDueDate());
        task.setEstimatedHours(dto.getEstimatedHours());
        task.setDepartment(department);

        if (dto.getAssignedEmployeeId() != null) {

            Employee employee = employeeRepository
                    .findById(dto.getAssignedEmployeeId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Employee not found."));

            if (!Boolean.TRUE.equals(employee.getActive())) {
                throw new IllegalArgumentException(
                        "Cannot assign a task to an inactive employee.");
            }

            if (!employee.getDepartment().getId()
                    .equals(department.getId())) {
                throw new IllegalArgumentException(
                        "Employee must belong to the selected department.");
            }

            task.setAssignedEmployee(employee);
        }

        return convertToDTO(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskDTO> getAllTasks() {

        return taskRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskDTO getTaskById(Long id) {

        OperationalTask task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        return convertToDTO(task);
    }

    @Transactional(readOnly = true)
    public List<TaskDTO> getTasksByDepartment(Long departmentId) {

        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException(
                    "Department not found.");
        }

        return taskRepository.findByDepartmentId(departmentId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDTO> getTasksByEmployee(Long employeeId) {

        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException(
                    "Employee not found.");
        }

        return taskRepository.findByAssignedEmployeeId(employeeId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDTO> getTasksByStatus(TaskStatus status) {

        return taskRepository.findByStatus(status)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional
    public TaskDTO updateTask(Long id, TaskDTO dto) {

        OperationalTask task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        if (task.getStatus() == TaskStatus.COMPLETED
                || task.getStatus() == TaskStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Completed or cancelled tasks cannot be edited.");
        }

        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Task title is required.");
        }

        if (dto.getDueDate() == null
                || dto.getDueDate().isBefore(task.getCreatedAt())) {
            throw new IllegalArgumentException(
                    "Due date must be on or after the task creation date.");
        }

        if (dto.getEstimatedHours() == null
                || dto.getEstimatedHours() <= 0) {
            throw new IllegalArgumentException(
                    "Estimated hours must be greater than zero.");
        }

        Department department = task.getDepartment();

        if (dto.getDepartmentId() != null) {
            department = departmentRepository
                    .findById(dto.getDepartmentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Department not found."));
        }

        if (!Boolean.TRUE.equals(department.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot use an inactive department.");
        }

        Employee employee = null;

        if (dto.getAssignedEmployeeId() != null) {
            employee = employeeRepository
                    .findById(dto.getAssignedEmployeeId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Employee not found."));

            if (!Boolean.TRUE.equals(employee.getActive())
                    || !employee.getDepartment().getId()
                    .equals(department.getId())) {
                throw new IllegalArgumentException(
                        "Assigned employee must be active and belong to the task department.");
            }
        }

        task.setTitle(dto.getTitle().trim());
        task.setDescription(dto.getDescription());
        task.setPriority(dto.getPriority() == null
                ? task.getPriority() : dto.getPriority());
        task.setDueDate(dto.getDueDate());
        task.setEstimatedHours(dto.getEstimatedHours());
        task.setDepartment(department);
        task.setAssignedEmployee(employee);

        return convertToDTO(taskRepository.save(task));
    }

    @Transactional
    public TaskDTO updateTaskStatus(
            Long id, TaskStatusUpdateDTO dto) {

        OperationalTask task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        if (dto.getStatus() == null) {
            throw new IllegalArgumentException(
                    "New task status is required.");
        }

        TaskStatus previousStatus = task.getStatus();
        TaskStatus newStatus = dto.getStatus();

        if (previousStatus == newStatus) {
            throw new IllegalArgumentException(
                    "Task already has this status.");
        }

        if (previousStatus == TaskStatus.COMPLETED
                || previousStatus == TaskStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Completed or cancelled tasks cannot be reopened.");
        }

        if (newStatus == TaskStatus.PENDING) {
            throw new IllegalArgumentException(
                    "A task cannot be moved back to PENDING.");
        }

        if (newStatus == TaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
        } else {
            task.setCompletedAt(null);
        }

        task.setStatus(newStatus);

        historyService.recordStatusChange(
                task, previousStatus, newStatus, dto.getRemarks());

        return convertToDTO(taskRepository.save(task));
    }

    @Transactional
    public void deleteTask(Long id) {

        OperationalTask task = taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with ID: " + id));

        historyService.deleteTaskHistory(id);
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public List<TaskStatusHistory> getTaskHistory(Long taskId) {

        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException(
                    "Task not found with ID: " + taskId);
        }

        return historyService.getTaskHistory(taskId);
    }
}
