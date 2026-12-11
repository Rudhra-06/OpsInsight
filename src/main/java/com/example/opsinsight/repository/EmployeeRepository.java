
package com.example.opsinsight.repository;

import com.example.opsinsight.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository
        extends JpaRepository<Employee, Long> {

    List<Employee> findByDepartmentId(Long departmentId);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Employee> findByEmailIgnoreCase(String email);

    long countByDepartmentId(Long departmentId);

    long countByActive(Boolean active);

    @Query("select e.department.id, count(e) from Employee e group by e.department.id")
    List<Object[]> countEmployeesByDepartment();
}
