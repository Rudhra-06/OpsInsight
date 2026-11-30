
import "../styles/Dashboard.css";
import React, { useEffect, useState } from "react";
import {
  ClipboardList,
  CheckCircle,
  Clock,
  AlertTriangle,
  Users,
  Building2,
  RefreshCw,
} from "lucide-react";

import {
  getTasks,
  getDepartments,
  getEmployees,
} from "../services/api";

import StatCard from "../components/StatCard";
import TaskChart from "../components/TaskChart";
import DepartmentChart from "../components/DepartmentChart";
import RecentTasks from "../components/RecentTasks";

function Dashboard() {
  const [tasks, setTasks] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadDashboard = async () => {
    try {
      setLoading(true);
      setError("");

      const [taskResponse, departmentResponse, employeeResponse] =
        await Promise.all([
          getTasks(),
          getDepartments(),
          getEmployees(),
        ]);

      setTasks(taskResponse.data);
      setDepartments(departmentResponse.data);
      setEmployees(employeeResponse.data);
    } catch (err) {
      console.error("Dashboard loading error:", err);
      setError("Unable to load dashboard data. Check your backend connection.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const completed = tasks.filter(
    (task) => task.status === "COMPLETED"
  ).length;

  const pending = tasks.filter(
    (task) => task.status === "PENDING"
  ).length;

  const delayed = tasks.filter(
    (task) => task.status === "DELAYED"
  ).length;

  const inProgress = tasks.filter(
    (task) => task.status === "IN_PROGRESS"
  ).length;

  const completionRate = tasks.length
    ? Math.round((completed / tasks.length) * 100)
    : 0;

  if (loading) {
    return <div className="loading">Loading OpsInsight dashboard...</div>;
  }

  if (error) {
    return (
      <div className="error-container">
        <AlertTriangle size={32} />
        <h3>Dashboard unavailable</h3>
        <p>{error}</p>
        <button onClick={loadDashboard}>Retry</button>
      </div>
    );
  }

  return (
    <div className="dashboard-content">
      <div className="welcome-section">
        <div>
          <h1>Business Overview</h1>
          <p>Here's what's happening across your organisation today.</p>
        </div>

        <button className="refresh-btn" onClick={loadDashboard}>
          <RefreshCw size={16} />
          Refresh Data
        </button>
      </div>

      <div className="stats-grid">
        <StatCard
          title="Total Tasks"
          value={tasks.length}
          subtitle="All operational tasks"
          icon={ClipboardList}
          color="blue"
        />

        <StatCard
          title="Completed Tasks"
          value={completed}
          subtitle={`${completionRate}% completion rate`}
          icon={CheckCircle}
          color="green"
        />

        <StatCard
          title="In Progress"
          value={inProgress}
          subtitle="Currently being worked on"
          icon={Clock}
          color="purple"
        />

        <StatCard
          title="Delayed Tasks"
          value={delayed}
          subtitle="Require attention"
          icon={AlertTriangle}
          color="red"
        />

        <StatCard
          title="Employees"
          value={employees.filter((e) => e.active).length}
          subtitle="Active employees"
          icon={Users}
          color="orange"
        />

        <StatCard
          title="Departments"
          value={departments.length}
          subtitle="Across the organisation"
          icon={Building2}
          color="teal"
        />
      </div>

      <div className="charts-grid">
        <TaskChart tasks={tasks} />
        <DepartmentChart
          departments={departments}
          tasks={tasks}
        />
      </div>

      <RecentTasks tasks={tasks} />

      <div className="summary-note">
        <strong>Operations Summary</strong>
        <p>
          Your organisation has {tasks.length} operational tasks,
          with {completed} completed and {delayed} delayed.
          {pending} tasks are still pending.
        </p>
      </div>
    </div>
  );
}

export default Dashboard;
