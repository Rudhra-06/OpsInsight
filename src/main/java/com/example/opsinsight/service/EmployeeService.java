
package com.example.opsinsight.service;

import com.example.opsinsight.dto.EmployeeDTO;
import com.example.opsinsight.entity.Department;
import com.example.opsinsight.entity.Employee;
import com.example.opsinsight.exception.ResourceNotFoundException;
import com.example.opsinsight.repository.DepartmentRepository;
import com.example.opsinsight.repository.EmployeeRepository;
import com.example.opsinsight.repository.OperationalTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final OperationalTaskRepository taskRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            OperationalTaskRepository taskRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.taskRepository = taskRepository;
    }

    private EmployeeDTO convertToDTO(Employee employee) {

        EmployeeDTO dto = new EmployeeDTO();

        dto.setId(employee.getId());
        dto.setName(employee.getName());
        dto.setEmail(employee.getEmail());
        dto.setDesignation(employee.getDesignation());
        dto.setJoiningDate(employee.getJoiningDate());
        dto.setWeeklyCapacityHours(employee.getWeeklyCapacityHours());
        dto.setActive(employee.getActive());
        dto.setDepartmentId(employee.getDepartment().getId());
        dto.setDepartmentName(employee.getDepartment().getName());

        return dto;
    }

    @Transactional
    public EmployeeDTO createEmployee(EmployeeDTO dto) {

        if (dto.getName() == null || dto.getName().isBlank()
                || dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "Employee name and email are required.");
        }

        if (dto.getDepartmentId() == null) {
            throw new IllegalArgumentException(
                    "Department ID is required.");
        }

        if (employeeRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            throw new IllegalArgumentException(
                    "Employee email already exists.");
        }

        Department department = departmentRepository
                .findById(dto.getDepartmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Department not found."));

        if (!Boolean.TRUE.equals(department.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign employee to an inactive department.");
        }

        Employee employee = new Employee();

        employee.setName(dto.getName().trim());
        employee.setEmail(dto.getEmail().trim().toLowerCase());
        employee.setDesignation(dto.getDesignation());
        employee.setJoiningDate(dto.getJoiningDate() == null
                ? LocalDate.now() : dto.getJoiningDate());

        double capacity = dto.getWeeklyCapacityHours() == null
                ? 40.0 : dto.getWeeklyCapacityHours();

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Weekly capacity must be greater than zero.");
        }

        employee.setWeeklyCapacityHours(capacity);
        employee.setActive(true);
        employee.setDepartment(department);

        return convertToDTO(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public List<EmployeeDTO> getAllEmployees() {

        return employeeRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeDTO getEmployeeById(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + id));

        return convertToDTO(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeDTO> getEmployeesByDepartment(Long departmentId) {

        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException(
                    "Department not found.");
        }

        return employeeRepository.findByDepartmentId(departmentId)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional
    public EmployeeDTO updateEmployee(Long id, EmployeeDTO dto) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + id));

        if (dto.getName() == null || dto.getName().isBlank()
                || dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "Employee name and email are required.");
        }

        if (!employee.getEmail().equalsIgnoreCase(dto.getEmail())
                && employeeRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            throw new IllegalArgumentException(
                    "Email already belongs to another employee.");
        }

        Department department = employee.getDepartment();

        if (dto.getDepartmentId() != null) {
            department = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Department not found."));
        }

        if (!Boolean.TRUE.equals(department.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign employee to an inactive department.");
        }

        employee.setName(dto.getName().trim());
        employee.setEmail(dto.getEmail().trim().toLowerCase());
        employee.setDesignation(dto.getDesignation());
        if (dto.getJoiningDate() != null) {
            employee.setJoiningDate(dto.getJoiningDate());
        }
        employee.setDepartment(department);

        if (dto.getWeeklyCapacityHours() != null) {
            if (dto.getWeeklyCapacityHours() <= 0) {
                throw new IllegalArgumentException(
                        "Weekly capacity must be greater than zero.");
            }
            employee.setWeeklyCapacityHours(
                    dto.getWeeklyCapacityHours());
        }

        if (dto.getActive() != null) {
            employee.setActive(dto.getActive());
        }

        return convertToDTO(employeeRepository.save(employee));
    }

    @Transactional
    public void deleteEmployee(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + id));

        if (taskRepository.countByAssignedEmployeeId(id) > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete an employee with assigned tasks. Deactivate the employee instead.");
        }

        employeeRepository.delete(employee);
    }
}
