
package com.example.opsinsight.entity;

import com.example.opsinsight.enums.TaskStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "task_status_history")
public class TaskStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private OperationalTask task;

    @Enumerated(EnumType.STRING)
    private TaskStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus newStatus;

    private LocalDateTime changedAt;

    @Column(length = 500)
    private String remarks;

    @PrePersist
    public void prePersist() {
        changedAt = LocalDateTime.now();
    }

    public TaskStatusHistory() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OperationalTask getTask() { return task; }
    public void setTask(OperationalTask task) { this.task = task; }

    public TaskStatus getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(TaskStatus previousStatus) {
        this.previousStatus = previousStatus;
    }

    public TaskStatus getNewStatus() { return newStatus; }
    public void setNewStatus(TaskStatus newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getChangedAt() { return changedAt; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
