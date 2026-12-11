import React, { useEffect, useMemo, useState } from "react";
import { Edit3, Eye, Plus, Search, Trash2, ClipboardList, X } from "lucide-react";
import {
  createTask,
  deleteTask,
  getDepartments,
  getEmployees,
  getTasks,
  updateTask,
  updateTaskStatus,
} from "../services/api";
import "../styles/Management.css";

const emptyTask = {
  title: "",
  description: "",
  departmentId: "",
  assignedEmployeeId: "",
  priority: "MEDIUM",
  estimatedHours: 4,
  dueDate: "",
};

const toDateTimeLocal = (value) => value ? value.slice(0, 16) : "";

function Tasks() {
  const [tasks, setTasks] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [departmentFilter, setDepartmentFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [priorityFilter, setPriorityFilter] = useState("");
  const [modal, setModal] = useState(null);
  const [form, setForm] = useState(emptyTask);
  const [saving, setSaving] = useState(false);

  const load = async () => {
    try {
      setLoading(true);
      setError("");
      const [taskResponse, departmentResponse, employeeResponse] = await Promise.all([
        getTasks(), getDepartments(), getEmployees(),
      ]);
      setTasks(taskResponse.data);
      setDepartments(departmentResponse.data);
      setEmployees(employeeResponse.data);
    } catch (err) {
      setError("Unable to load operational tasks.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const filtered = useMemo(() => tasks.filter((task) => {
    const term = search.toLowerCase();
    return (!term || task.title.toLowerCase().includes(term) || task.description?.toLowerCase().includes(term) || task.assignedEmployeeName?.toLowerCase().includes(term))
      && (!departmentFilter || String(task.departmentId) === departmentFilter)
      && (!statusFilter || task.status === statusFilter)
      && (!priorityFilter || task.priority === priorityFilter);
  }), [tasks, search, departmentFilter, statusFilter, priorityFilter]);

  const openForm = (task = null) => {
    setForm(task ? {
      ...task,
      departmentId: String(task.departmentId),
      assignedEmployeeId: task.assignedEmployeeId ? String(task.assignedEmployeeId) : "",
      dueDate: toDateTimeLocal(task.dueDate),
    } : { ...emptyTask, departmentId: departments[0]?.id ? String(departments[0].id) : "" });
    setModal(task ? "edit" : "add");
  };

  const save = async (event) => {
    event.preventDefault();
    try {
      setSaving(true);
      setError("");
      const payload = {
        ...form,
        departmentId: Number(form.departmentId),
        assignedEmployeeId: form.assignedEmployeeId ? Number(form.assignedEmployeeId) : null,
        estimatedHours: Number(form.estimatedHours),
        dueDate: form.dueDate.slice(0, 19),
      };
      if (modal === "edit") await updateTask(form.id, payload);
      else await createTask(payload);
      setModal(null);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save the task.");
    } finally {
      setSaving(false);
    }
  };

  const changeStatus = async (task, status) => {
    if (!status || status === task.status) return;
    try {
      setError("");
      await updateTaskStatus(task.id, { status, remarks: `Status changed from ${task.status} to ${status}.` });
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to update task status.");
    }
  };

  const remove = async (task) => {
    if (!window.confirm(`Delete "${task.title}"?`)) return;
    try {
      await deleteTask(task.id);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to delete the task.");
    }
  };

  const availableEmployees = employees.filter((employee) => String(employee.departmentId) === String(form.departmentId));

  if (loading) return <div className="loading">Loading operational tasks...</div>;

  return (
    <div className="management-page">
      <div className="page-heading">
        <div><h1>Tasks</h1><p>Plan, assign and track operational work across the organisation.</p></div>
        <button className="primary-btn" onClick={() => openForm()}><Plus size={17} /> Add Task</button>
      </div>
      {error && <div className="inline-error">{error}</div>}
      <div className="filter-bar">
        <label className="search-field"><Search size={16} /><input placeholder="Search tasks or assignees..." value={search} onChange={(e) => setSearch(e.target.value)} /></label>
        <select value={departmentFilter} onChange={(e) => setDepartmentFilter(e.target.value)}><option value="">All departments</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select>
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}><option value="">All statuses</option>{["PENDING", "IN_PROGRESS", "COMPLETED", "DELAYED", "CANCELLED"].map((status) => <option key={status} value={status}>{status.replace("_", " ")}</option>)}</select>
        <select value={priorityFilter} onChange={(e) => setPriorityFilter(e.target.value)}><option value="">All priorities</option>{["LOW", "MEDIUM", "HIGH", "CRITICAL"].map((priority) => <option key={priority} value={priority}>{priority}</option>)}</select>
      </div>
      {filtered.length === 0 ? <div className="empty-state"><ClipboardList size={34} /><h3>No tasks found</h3><p>Try changing the filters or create a new operational task.</p></div> : (
        <div className="table-card"><div className="table-wrapper"><table className="management-table task-table">
          <thead><tr><th>Task</th><th>Department</th><th>Assignee</th><th>Priority</th><th>Due date</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>{filtered.map((task) => (
            <tr key={task.id}>
              <td><strong>{task.title}</strong><small>{task.description}</small></td>
              <td>{task.departmentName}</td><td>{task.assignedEmployeeName || "Unassigned"}</td>
              <td><span className={`priority ${task.priority.toLowerCase()}`}>{task.priority}</span></td>
              <td>{task.dueDate ? new Date(task.dueDate).toLocaleDateString() : "-"}</td>
              <td><select className={`status-select ${task.status.toLowerCase()}`} value={task.status} onChange={(e) => changeStatus(task, e.target.value)} disabled={task.status === "COMPLETED" || task.status === "CANCELLED"}>{["PENDING", "IN_PROGRESS", "COMPLETED", "DELAYED", "CANCELLED"].map((status) => <option key={status} value={status}>{status.replace("_", " ")}</option>)}</select></td>
              <td><div className="table-actions"><button aria-label="View task" onClick={() => setModal({ type: "view", task })}><Eye size={15} /></button><button aria-label="Edit task" disabled={task.status === "COMPLETED" || task.status === "CANCELLED"} onClick={() => openForm(task)}><Edit3 size={15} /></button><button aria-label="Delete task" onClick={() => remove(task)}><Trash2 size={15} /></button></div></td>
            </tr>
          ))}</tbody>
        </table></div></div>
      )}
      {modal && <div className="modal-backdrop" onMouseDown={() => setModal(null)}><div className="modal wide-modal" onMouseDown={(event) => event.stopPropagation()}>
        <div className="modal-heading"><h2>{modal === "view" ? "Task Details" : modal === "edit" ? "Edit Task" : "Add Task"}</h2><button aria-label="Close" onClick={() => setModal(null)}><X size={19} /></button></div>
        {modal === "view" ? <div className="detail-list"><div><span>Title</span><strong>{modal.task.title}</strong></div><div><span>Description</span><strong>{modal.task.description || "-"}</strong></div><div><span>Department</span><strong>{modal.task.departmentName}</strong></div><div><span>Assigned to</span><strong>{modal.task.assignedEmployeeName || "Unassigned"}</strong></div><div><span>Priority</span><strong>{modal.task.priority}</strong></div><div><span>Status</span><strong>{modal.task.status.replace("_", " ")}</strong></div><div><span>Due date</span><strong>{new Date(modal.task.dueDate).toLocaleString()}</strong></div><div><span>Estimated effort</span><strong>{modal.task.estimatedHours} hours</strong></div></div> : (
          <form onSubmit={save} className="form-grid">
            <label className="full-width">Title<input required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} /></label>
            <label className="full-width">Description<textarea rows="3" value={form.description || ""} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
            <label>Department<select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value, assignedEmployeeId: "" })}>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></label>
            <label>Assigned employee<select value={form.assignedEmployeeId} onChange={(e) => setForm({ ...form, assignedEmployeeId: e.target.value })}><option value="">Unassigned</option>{availableEmployees.map((employee) => <option key={employee.id} value={employee.id}>{employee.name}</option>)}</select></label>
            <label>Priority<select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>{["LOW", "MEDIUM", "HIGH", "CRITICAL"].map((priority) => <option key={priority}>{priority}</option>)}</select></label>
            <label>Estimated hours<input required min="1" type="number" value={form.estimatedHours} onChange={(e) => setForm({ ...form, estimatedHours: e.target.value })} /></label>
            <label className="full-width">Due date<input required type="datetime-local" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></label>
            <div className="form-actions full-width"><button type="button" onClick={() => setModal(null)}>Cancel</button><button className="primary-btn" disabled={saving}>{saving ? "Saving..." : "Save Task"}</button></div>
          </form>
        )}
      </div></div>}
    </div>
  );
}

export default Tasks;