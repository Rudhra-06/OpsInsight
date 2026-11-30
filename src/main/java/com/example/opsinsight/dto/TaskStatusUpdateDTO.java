
package com.example.opsinsight.dto;

import com.example.opsinsight.enums.TaskStatus;

public class TaskStatusUpdateDTO {

    private TaskStatus status;
    private String remarks;

    public TaskStatusUpdateDTO() {}

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
