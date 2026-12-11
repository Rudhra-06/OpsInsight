
package com.example.opsinsight.service;

import com.example.opsinsight.dto.DepartmentDTO;
import com.example.opsinsight.entity.Department;
import com.example.opsinsight.exception.ResourceNotFoundException;
import com.example.opsinsight.repository.DepartmentRepository;
import com.example.opsinsight.repository.EmployeeRepository;
import com.example.opsinsight.repository.OperationalTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final OperationalTaskRepository taskRepository;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            OperationalTaskRepository taskRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.taskRepository = taskRepository;
    }

    private DepartmentDTO convertToDTO(Department department) {

        return new DepartmentDTO(
                department.getId(),
                department.getName(),
                department.getCode(),
                department.getDescription(),
                department.getManager(),
                department.getActive(),
                department.getCreatedAt(),
                employeeRepository.countByDepartmentId(department.getId())
        );
    }

    @Transactional
    public DepartmentDTO createDepartment(DepartmentDTO dto) {

        if (dto.getName() == null || dto.getName().isBlank()
                || dto.getCode() == null || dto.getCode().isBlank()) {
            throw new IllegalArgumentException(
                    "Department name and code are required.");
        }

        if (departmentRepository.existsByNameIgnoreCase(dto.getName())) {
            throw new IllegalArgumentException(
                    "Department name already exists.");
        }

        if (departmentRepository.existsByCodeIgnoreCase(dto.getCode())) {
            throw new IllegalArgumentException(
                    "Department code already exists.");
        }

        Department department = new Department();

        department.setName(dto.getName().trim());
        department.setCode(dto.getCode().trim().toUpperCase());
        department.setDescription(dto.getDescription());
        department.setManager(dto.getManager());
        department.setActive(true);

        return convertToDTO(departmentRepository.save(department));
    }

    @Transactional(readOnly = true)
    public List<DepartmentDTO> getAllDepartments() {

        Map<Long, Long> employeeCounts = new HashMap<>();
        employeeRepository.countEmployeesByDepartment()
                .forEach(row -> employeeCounts.put(
                        ((Number) row[0]).longValue(),
                        ((Number) row[1]).longValue()));

        return departmentRepository.findAll()
                .stream()
                .map(department -> new DepartmentDTO(
                        department.getId(),
                        department.getName(),
                        department.getCode(),
                        department.getDescription(),
                        department.getManager(),
                        department.getActive(),
                        department.getCreatedAt(),
                        employeeCounts.getOrDefault(department.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentDTO getDepartmentById(Long id) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + id));

        return convertToDTO(department);
    }

    @Transactional
    public DepartmentDTO updateDepartment(Long id, DepartmentDTO dto) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + id));

        if (dto.getName() == null || dto.getName().isBlank()
                || dto.getCode() == null || dto.getCode().isBlank()) {
            throw new IllegalArgumentException(
                    "Department name and code are required.");
        }

        if (departmentRepository.existsByNameIgnoreCase(dto.getName())
                && !department.getName().equalsIgnoreCase(dto.getName())) {
            throw new IllegalArgumentException(
                    "Department name already exists.");
        }

        if (departmentRepository.existsByCodeIgnoreCase(dto.getCode())
                && !department.getCode().equalsIgnoreCase(dto.getCode())) {
            throw new IllegalArgumentException(
                    "Department code already exists.");
        }

        department.setName(dto.getName().trim());
        department.setCode(dto.getCode().trim().toUpperCase());
        department.setDescription(dto.getDescription());
        department.setManager(dto.getManager());

        if (dto.getActive() != null) {
            department.setActive(dto.getActive());
        }

        return convertToDTO(departmentRepository.save(department));
    }

    @Transactional
    public void deleteDepartment(Long id) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found with ID: " + id));

        if (employeeRepository.countByDepartmentId(id) > 0
                || taskRepository.countByDepartmentId(id) > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete department with existing employees or tasks. Deactivate it instead.");
        }

        departmentRepository.delete(department);
    }
}
