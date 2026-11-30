
import React from "react";
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from "recharts";

function DepartmentChart({ departments, tasks }) {
  const data = departments.map((department) => {
    const departmentTasks = tasks.filter(
      (task) => task.departmentId === department.id
    );

    return {
      name: department.name,
      completed: departmentTasks.filter(
        (task) => task.status === "COMPLETED"
      ).length,
      inProgress: departmentTasks.filter(
        (task) => task.status === "IN_PROGRESS"
      ).length,
      pending: departmentTasks.filter(
        (task) => task.status === "PENDING"
      ).length,
      delayed: departmentTasks.filter(
        (task) => task.status === "DELAYED"
      ).length,
    };
  });

  return (
    <div className="chart-card">
      <div className="section-heading">
        <div>
          <h3>Department Performance</h3>
          <p>Task distribution across departments</p>
        </div>
      </div>

      {departments.length === 0 ? (
        <p className="empty-message">No department data available.</p>
      ) : (
        <ResponsiveContainer width="100%" height={300}>
          <BarChart data={data} margin={{ top: 10, right: 10, left: -20, bottom: 5 }}>
            <CartesianGrid strokeDasharray="3 3" vertical={false} />
            <XAxis dataKey="name" tick={{ fontSize: 11 }} />
            <YAxis allowDecimals={false} />
            <Tooltip />
            <Bar dataKey="completed" name="Completed" stackId="a" fill="#55A88B" />
            <Bar dataKey="inProgress" name="In Progress" stackId="a" fill="#7487DB" />
            <Bar dataKey="pending" name="Pending" stackId="a" fill="#E8B86D" />
            <Bar dataKey="delayed" name="Delayed" stackId="a" fill="#D97878" radius={[4, 4, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      )}
    </div>
  );
}

export default DepartmentChart;
