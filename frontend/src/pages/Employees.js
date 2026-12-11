import React, { useEffect, useMemo, useState } from "react";
import { Edit3, Eye, Plus, Search, Trash2, UserRound, X } from "lucide-react";
import {
  createEmployee,
  deleteEmployee,
  getDepartments,
  getEmployees,
  updateEmployee,
} from "../services/api";
import "../styles/Management.css";

const emptyEmployee = { name: "", email: "", designation: "", departmentId: "", joiningDate: "", weeklyCapacityHours: 40, active: true };

function Employees() {
  const [employees, setEmployees] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [departmentFilter, setDepartmentFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [modal, setModal] = useState(null);
  const [form, setForm] = useState(emptyEmployee);
  const [saving, setSaving] = useState(false);

  const load = async () => {
    try {
      setLoading(true);
      setError("");
      const [employeeResponse, departmentResponse] = await Promise.all([getEmployees(), getDepartments()]);
      setEmployees(employeeResponse.data);
      setDepartments(departmentResponse.data);
    } catch (err) {
      setError("Unable to load employees.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const filtered = useMemo(() => employees.filter((employee) => {
    const term = search.toLowerCase();
    return (!term || employee.name.toLowerCase().includes(term) || employee.email.toLowerCase().includes(term) || employee.designation?.toLowerCase().includes(term))
      && (!departmentFilter || String(employee.departmentId) === departmentFilter)
      && (!statusFilter || String(employee.active) === statusFilter);
  }), [employees, search, departmentFilter, statusFilter]);

  const openForm = (employee = null) => {
    setForm(employee ? { ...employee, departmentId: String(employee.departmentId) } : { ...emptyEmployee, departmentId: departments[0]?.id ? String(departments[0].id) : "" });
    setModal(employee ? "edit" : "add");
  };

  const save = async (event) => {
    event.preventDefault();
    try {
      setSaving(true);
      setError("");
      const payload = { ...form, departmentId: Number(form.departmentId), weeklyCapacityHours: Number(form.weeklyCapacityHours) };
      if (modal === "edit") await updateEmployee(form.id, payload);
      else await createEmployee(payload);
      setModal(null);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save the employee.");
    } finally {
      setSaving(false);
    }
  };

  const remove = async (employee) => {
    if (!window.confirm(`Delete ${employee.name}?`)) return;
    try {
      await deleteEmployee(employee.id);
      await load();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to delete the employee.");
    }
  };

  if (loading) return <div className="loading">Loading employees...</div>;

  return (
    <div className="management-page">
      <div className="page-heading">
        <div><h1>Employees</h1><p>Manage people, roles, capacity and department assignments.</p></div>
        <button className="primary-btn" onClick={() => openForm()}><Plus size={17} /> Add Employee</button>
      </div>
      {error && <div className="inline-error">{error}</div>}
      <div className="filter-bar">
        <label className="search-field"><Search size={16} /><input placeholder="Search name, email or role..." value={search} onChange={(e) => setSearch(e.target.value)} /></label>
        <select value={departmentFilter} onChange={(e) => setDepartmentFilter(e.target.value)}><option value="">All departments</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select>
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}><option value="">All statuses</option><option value="true">Active</option><option value="false">Inactive</option></select>
      </div>
      {filtered.length === 0 ? <div className="empty-state"><UserRound size={34} /><h3>No employees found</h3><p>Try changing your filters or add a new employee.</p></div> : (
        <div className="table-card"><div className="table-wrapper"><table className="management-table">
          <thead><tr><th>Employee</th><th>Department</th><th>Designation</th><th>Joined</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>{filtered.map((employee) => (
            <tr key={employee.id}>
              <td><div className="employee-cell"><span>{employee.name.split(" ").map((part) => part[0]).join("").slice(0, 2)}</span><div><strong>{employee.name}</strong><small>{employee.email}</small></div></div></td>
              <td>{employee.departmentName}</td><td>{employee.designation || "-"}</td><td>{employee.joiningDate || "-"}</td>
              <td><span className={`status ${employee.active ? "completed" : "cancelled"}`}>{employee.active ? "Active" : "Inactive"}</span></td>
              <td><div className="table-actions"><button aria-label="View employee" onClick={() => setModal({ type: "view", employee })}><Eye size={15} /></button><button aria-label="Edit employee" onClick={() => openForm(employee)}><Edit3 size={15} /></button><button aria-label="Delete employee" onClick={() => remove(employee)}><Trash2 size={15} /></button></div></td>
            </tr>
          ))}</tbody>
        </table></div></div>
      )}
      {modal && <div className="modal-backdrop" onMouseDown={() => setModal(null)}><div className="modal" onMouseDown={(event) => event.stopPropagation()}>
        <div className="modal-heading"><h2>{modal === "view" ? "Employee Details" : modal === "edit" ? "Edit Employee" : "Add Employee"}</h2><button aria-label="Close" onClick={() => setModal(null)}><X size={19} /></button></div>
        {modal === "view" ? <div className="detail-list"><div><span>Name</span><strong>{modal.employee.name}</strong></div><div><span>Email</span><strong>{modal.employee.email}</strong></div><div><span>Department</span><strong>{modal.employee.departmentName}</strong></div><div><span>Designation</span><strong>{modal.employee.designation || "-"}</strong></div><div><span>Joining date</span><strong>{modal.employee.joiningDate || "-"}</strong></div><div><span>Weekly capacity</span><strong>{modal.employee.weeklyCapacityHours} hours</strong></div><div><span>Status</span><strong>{modal.employee.active ? "Active" : "Inactive"}</strong></div></div> : (
          <form onSubmit={save} className="form-grid">
            <label>Name<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></label>
            <label>Email<input required type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
            <label>Department<select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></label>
            <label>Designation<input value={form.designation || ""} onChange={(e) => setForm({ ...form, designation: e.target.value })} /></label>
            <label>Joining date<input required type="date" value={form.joiningDate || ""} onChange={(e) => setForm({ ...form, joiningDate: e.target.value })} /></label>
            <label>Weekly capacity<input required min="1" type="number" value={form.weeklyCapacityHours} onChange={(e) => setForm({ ...form, weeklyCapacityHours: e.target.value })} /></label>
            <label>Status<select value={String(form.active)} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}><option value="true">Active</option><option value="false">Inactive</option></select></label>
            <div className="form-actions full-width"><button type="button" onClick={() => setModal(null)}>Cancel</button><button className="primary-btn" disabled={saving}>{saving ? "Saving..." : "Save Employee"}</button></div>
          </form>
        )}
      </div></div>}
    </div>
  );
}

export default Employees;