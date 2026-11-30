
import React from "react";
import { ArrowUpRight } from "lucide-react";

function RecentTasks({ tasks }) {
  const recentTasks = [...tasks]
    .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
    .slice(0, 6);

  return (
    <div className="recent-card">
      <div className="section-heading">
        <div>
          <h3>Recent Operational Tasks</h3>
          <p>Latest activities across departments</p>
        </div>
        <ArrowUpRight size={19} />
      </div>

      <div className="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>Task</th>
              <th>Department</th>
              <th>Assigned To</th>
              <th>Priority</th>
              <th>Status</th>
            </tr>
          </thead>

          <tbody>
            {recentTasks.map((task) => (
              <tr key={task.id}>
                <td className="task-title">{task.title}</td>
                <td>{task.departmentName}</td>
                <td>{task.assignedEmployeeName || "Unassigned"}</td>
                <td>
                  <span className={`priority ${task.priority?.toLowerCase()}`}>
                    {task.priority}
                  </span>
                </td>
                <td>
                  <span className={`status ${task.status?.toLowerCase()}`}>
                    {task.status?.replace("_", " ")}
                  </span>
                </td>
              </tr>
            ))}

            {recentTasks.length === 0 && (
              <tr>
                <td colSpan="5" className="empty-message">
                  No operational tasks found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default RecentTasks;
