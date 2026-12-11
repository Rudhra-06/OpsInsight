package com.example.opsinsight.service;

import com.example.opsinsight.dto.AnalyticsDTO;
import com.example.opsinsight.entity.Department;
import com.example.opsinsight.entity.OperationalTask;
import com.example.opsinsight.enums.TaskPriority;
import com.example.opsinsight.enums.TaskStatus;
import com.example.opsinsight.repository.DepartmentRepository;
import com.example.opsinsight.repository.EmployeeRepository;
import com.example.opsinsight.repository.OperationalTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AnalyticsService {
    private final OperationalTaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public AnalyticsService(OperationalTaskRepository taskRepository,
                            EmployeeRepository employeeRepository,
                            DepartmentRepository departmentRepository) {
        this.taskRepository = taskRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsDTO getAnalytics() {
        List<OperationalTask> tasks = taskRepository.findAll();
        List<Department> departments = departmentRepository.findAll();
        long totalEmployees = employeeRepository.count();
        long activeEmployees = employeeRepository.findAll().stream()
                .filter(employee -> Boolean.TRUE.equals(employee.getActive()))
                .count();
        LocalDateTime now = LocalDateTime.now();

        Map<TaskStatus, Long> statusCounts = new LinkedHashMap<>();
        Map<TaskPriority, Long> priorityCounts = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            statusCounts.put(status, tasks.stream().filter(task -> task.getStatus() == status).count());
        }
        for (TaskPriority priority : TaskPriority.values()) {
            priorityCounts.put(priority, tasks.stream().filter(task -> task.getPriority() == priority).count());
        }

        long completed = statusCounts.getOrDefault(TaskStatus.COMPLETED, 0L);
        long overdue = tasks.stream()
                .filter(task -> task.getStatus() != TaskStatus.COMPLETED
                        && task.getStatus() != TaskStatus.CANCELLED
                        && task.getDueDate().isBefore(now))
                .count();

        AnalyticsDTO dto = new AnalyticsDTO();
        dto.setTotalTasks(tasks.size());
        dto.setCompletedTasks(completed);
        dto.setInProgressTasks(statusCounts.getOrDefault(TaskStatus.IN_PROGRESS, 0L));
        dto.setPendingTasks(statusCounts.getOrDefault(TaskStatus.PENDING, 0L));
        dto.setDelayedTasks(statusCounts.getOrDefault(TaskStatus.DELAYED, 0L));
        dto.setOverdueTasks(overdue);
        dto.setTotalEmployees(totalEmployees);
        dto.setActiveEmployees(activeEmployees);
        dto.setTotalDepartments(departments.size());
        dto.setCompletionRate(tasks.isEmpty() ? 0 : Math.round(completed * 1000.0 / tasks.size()) / 10.0);
        dto.setStatusDistribution(statusCounts.entrySet().stream()
                .map(entry -> Map.<String, Object>of("name", entry.getKey().name(), "value", entry.getValue()))
                .toList());
        dto.setPriorityDistribution(priorityCounts.entrySet().stream()
                .map(entry -> Map.<String, Object>of("name", entry.getKey().name(), "value", entry.getValue()))
                .toList());
        dto.setDepartmentPerformance(departments.stream().map(department -> {
            List<OperationalTask> departmentTasks = tasks.stream()
                    .filter(task -> task.getDepartment().getId().equals(department.getId()))
                    .toList();
            long departmentCompleted = departmentTasks.stream()
                    .filter(task -> task.getStatus() == TaskStatus.COMPLETED).count();
            return Map.<String, Object>of(
                    "name", department.getName(),
                    "total", departmentTasks.size(),
                    "completed", departmentCompleted,
                    "completionRate", departmentTasks.isEmpty() ? 0
                            : Math.round(departmentCompleted * 1000.0 / departmentTasks.size()) / 10.0
            );
        }).toList());
        dto.setOverdueTrend(buildOverdueTrend(tasks));
        return dto;
    }

    private List<Map<String, Object>> buildOverdueTrend(List<OperationalTask> tasks) {
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int offset = 5; offset >= 0; offset--) {
            LocalDate month = today.minusMonths(offset).withDayOfMonth(1);
            long overdue = tasks.stream()
                    .filter(task -> task.getStatus() != TaskStatus.COMPLETED
                            && task.getStatus() != TaskStatus.CANCELLED)
                    .filter(task -> task.getDueDate().toLocalDate().getYear() == month.getYear()
                            && task.getDueDate().toLocalDate().getMonthValue() == month.getMonthValue()
                            && task.getDueDate().toLocalDate().isBefore(today))
                    .count();
            trend.add(Map.of(
                    "month", month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    "overdue", overdue
            ));
        }
        return trend;
    }
}
