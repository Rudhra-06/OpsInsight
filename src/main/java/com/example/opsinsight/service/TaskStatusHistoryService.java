
package com.example.opsinsight.service;

import com.example.opsinsight.entity.OperationalTask;
import com.example.opsinsight.entity.TaskStatusHistory;
import com.example.opsinsight.enums.TaskStatus;
import com.example.opsinsight.repository.TaskStatusHistoryRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskStatusHistoryService {

    private final TaskStatusHistoryRepository historyRepository;

    public TaskStatusHistoryService(
            TaskStatusHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public void recordStatusChange(
            OperationalTask task,
            TaskStatus previousStatus,
            TaskStatus newStatus,
            String remarks) {

        TaskStatusHistory history = new TaskStatusHistory();

        history.setTask(task);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setRemarks(remarks);

        historyRepository.save(history);
    }

    public List<TaskStatusHistory> getTaskHistory(Long taskId) {

        return historyRepository
                .findByTaskIdOrderByChangedAtAsc(taskId);
    }

    public boolean hasHistory(Long taskId) {
        return historyRepository.countByTaskId(taskId) > 0;
    }

    public void deleteTaskHistory(Long taskId) {
        historyRepository.deleteByTaskId(taskId);
    }
}
