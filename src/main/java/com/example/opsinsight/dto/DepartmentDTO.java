
package com.example.opsinsight.dto;

import java.time.LocalDateTime;

public class DepartmentDTO {

    private Long id;
    private String name;
    private String code;
    private String description;
    private String manager;
    private Boolean active;
    private LocalDateTime createdAt;
    private Long employeeCount;

    public DepartmentDTO() {}

    public DepartmentDTO(Long id, String name, String code,
                         String description, String manager, Boolean active,
                         LocalDateTime createdAt, Long employeeCount) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.description = description;
        this.manager = manager;
        this.active = active;
        this.createdAt = createdAt;
        this.employeeCount = employeeCount;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
    }

    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getEmployeeCount() { return employeeCount; }
    public void setEmployeeCount(Long employeeCount) { this.employeeCount = employeeCount; }
}
