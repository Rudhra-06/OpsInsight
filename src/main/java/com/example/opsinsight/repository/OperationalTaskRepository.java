
package com.example.opsinsight.repository;

import com.example.opsinsight.entity.OperationalTask;
import com.example.opsinsight.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OperationalTaskRepository
        extends JpaRepository<OperationalTask, Long> {

    List<OperationalTask> findByDepartmentId(Long departmentId);

    List<OperationalTask> findByAssignedEmployeeId(Long employeeId);

    List<OperationalTask> findByStatus(TaskStatus status);

    boolean existsByTitle(String title);

    List<OperationalTask> findByDepartmentIdAndStatus(
            Long departmentId, TaskStatus status);

    long countByDepartmentId(Long departmentId);

    long countByAssignedEmployeeId(Long employeeId);
}
