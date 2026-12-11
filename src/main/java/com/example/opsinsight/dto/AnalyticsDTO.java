package com.example.opsinsight.dto;

import java.util.List;
import java.util.Map;

public class AnalyticsDTO {
    private long totalTasks;
    private long completedTasks;
    private long inProgressTasks;
    private long pendingTasks;
    private long delayedTasks;
    private long overdueTasks;
    private long totalEmployees;
    private long activeEmployees;
    private long totalDepartments;
    private double completionRate;
    private List<Map<String, Object>> statusDistribution;
    private List<Map<String, Object>> priorityDistribution;
    private List<Map<String, Object>> departmentPerformance;
    private List<Map<String, Object>> overdueTrend;

    public long getTotalTasks() { return totalTasks; }
    public void setTotalTasks(long totalTasks) { this.totalTasks = totalTasks; }
    public long getCompletedTasks() { return completedTasks; }
    public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
    public long getInProgressTasks() { return inProgressTasks; }
    public void setInProgressTasks(long inProgressTasks) { this.inProgressTasks = inProgressTasks; }
    public long getPendingTasks() { return pendingTasks; }
    public void setPendingTasks(long pendingTasks) { this.pendingTasks = pendingTasks; }
    public long getDelayedTasks() { return delayedTasks; }
    public void setDelayedTasks(long delayedTasks) { this.delayedTasks = delayedTasks; }
    public long getOverdueTasks() { return overdueTasks; }
    public void setOverdueTasks(long overdueTasks) { this.overdueTasks = overdueTasks; }
    public long getTotalEmployees() { return totalEmployees; }
    public void setTotalEmployees(long totalEmployees) { this.totalEmployees = totalEmployees; }
    public long getActiveEmployees() { return activeEmployees; }
    public void setActiveEmployees(long activeEmployees) { this.activeEmployees = activeEmployees; }
    public long getTotalDepartments() { return totalDepartments; }
    public void setTotalDepartments(long totalDepartments) { this.totalDepartments = totalDepartments; }
    public double getCompletionRate() { return completionRate; }
    public void setCompletionRate(double completionRate) { this.completionRate = completionRate; }
    public List<Map<String, Object>> getStatusDistribution() { return statusDistribution; }
    public void setStatusDistribution(List<Map<String, Object>> statusDistribution) { this.statusDistribution = statusDistribution; }
    public List<Map<String, Object>> getPriorityDistribution() { return priorityDistribution; }
    public void setPriorityDistribution(List<Map<String, Object>> priorityDistribution) { this.priorityDistribution = priorityDistribution; }
    public List<Map<String, Object>> getDepartmentPerformance() { return departmentPerformance; }
    public void setDepartmentPerformance(List<Map<String, Object>> departmentPerformance) { this.departmentPerformance = departmentPerformance; }
    public List<Map<String, Object>> getOverdueTrend() { return overdueTrend; }
    public void setOverdueTrend(List<Map<String, Object>> overdueTrend) { this.overdueTrend = overdueTrend; }
}
