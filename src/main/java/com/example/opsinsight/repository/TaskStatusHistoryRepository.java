
package com.example.opsinsight.repository;

import com.example.opsinsight.entity.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TaskStatusHistoryRepository
        extends JpaRepository<TaskStatusHistory, Long> {

    List<TaskStatusHistory> findByTaskIdOrderByChangedAtAsc(Long taskId);
    long countByTaskId(Long taskId);
    void deleteByTaskId(Long taskId);
}
