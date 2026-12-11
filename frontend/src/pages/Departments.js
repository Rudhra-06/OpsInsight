import React, { useEffect, useState } from "react";
import { Building2, Edit3, Eye, Plus, Trash2, X } from "lucide-react";
import {
  createDepartment,
  deleteDepartment,
  getDepartments,
  updateDepartment,
} from "../services/api";
import "../styles/Management.css";

const emptyDepartment = {
  name: "",
  code: "",
  description: "",
  manager: "",
  active: true,
};

function Departments() {
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [modal, setModal] = useState(null);
  const [form, setForm] = useState(emptyDepartment);
  const [saving, setSaving] = useState(false);

  const loadDepartments = async () => {
    try {
      setLoading(true);
      setError("");
      const response = await getDepartments();
      setDepartments(response.data);
    } catch (err) {
      setError("Unable to load departments.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDepartments();
  }, []);

  const openForm = (department = null) => {
    setForm(department ? { ...department } : emptyDepartment);
    setModal(department ? "edit" : "add");
  };

  const submit = async (event) => {
    event.preventDefault();
    try {
      setSaving(true);
      setError("");
      if (modal === "edit") {
        await updateDepartment(form.id, form);
      } else {
        await createDepartment(form);
      }
      setModal(null);
      await loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to save the department.");
    } finally {
      setSaving(false);
    }
  };

  const remove = async (department) => {
    if (!window.confirm(`Delete ${department.name}?`)) return;
    try {
      setError("");
      await deleteDepartment(department.id);
      await loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to delete the department.");
    }
  };

  if (loading) return <div className="loading">Loading departments...</div>;

  return (
    <div className="management-page">
      <div className="page-heading">
        <div>
          <h1>Departments</h1>
          <p>Manage teams, ownership and organisational structure.</p>
        </div>
        <button className="primary-btn" onClick={() => openForm()}>
          <Plus size={17} /> Add Department
        </button>
      </div>

      {error && <div className="inline-error">{error}</div>}

      {departments.length === 0 ? (
        <div className="empty-state"><Building2 size={34} /><h3>No departments yet</h3><p>Add a department to begin organising employees and tasks.</p></div>
      ) : (
        <div className="card-grid">
          {departments.map((department) => (
            <article className="management-card" key={department.id}>
              <div className="card-title-row">
                <div className="entity-icon"><Building2 size={20} /></div>
                <span className={`status ${department.active ? "completed" : "cancelled"}`}>
                  {department.active ? "Active" : "Inactive"}
                </span>
              </div>
              <h3>{department.name}</h3>
              <span className="entity-code">{department.code}</span>
              <p>{department.description || "No description provided."}</p>
              <dl>
                <div><dt>Manager</dt><dd>{department.manager || "Not assigned"}</dd></div>
                <div><dt>Employees</dt><dd>{department.employeeCount ?? 0}</dd></div>
              </dl>
              <div className="card-actions">
                <button onClick={() => setModal({ type: "view", department })}><Eye size={15} /> View</button>
                <button onClick={() => openForm(department)}><Edit3 size={15} /> Edit</button>
                <button className="danger" onClick={() => remove(department)}><Trash2 size={15} /> Delete</button>
              </div>
            </article>
          ))}
        </div>
      )}

      {modal && (
        <div className="modal-backdrop" onMouseDown={() => setModal(null)}>
          <div className="modal" onMouseDown={(event) => event.stopPropagation()}>
            <div className="modal-heading">
              <h2>{modal === "view" ? "Department Details" : modal === "edit" ? "Edit Department" : "Add Department"}</h2>
              <button aria-label="Close" onClick={() => setModal(null)}><X size={19} /></button>
            </div>
            {modal === "view" ? (
              <div className="detail-list">
                <div><span>Name</span><strong>{modal.department.name}</strong></div>
                <div><span>Code</span><strong>{modal.department.code}</strong></div>
                <div><span>Manager</span><strong>{modal.department.manager || "Not assigned"}</strong></div>
                <div><span>Employees</span><strong>{modal.department.employeeCount ?? 0}</strong></div>
                <div><span>Status</span><strong>{modal.department.active ? "Active" : "Inactive"}</strong></div>
                <div><span>Description</span><strong>{modal.department.description || "No description"}</strong></div>
              </div>
            ) : (
              <form onSubmit={submit} className="form-grid">
                <label>Name<input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></label>
                <label>Code<input required maxLength={20} value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value.toUpperCase() })} /></label>
                <label>Manager<input value={form.manager || ""} onChange={(e) => setForm({ ...form, manager: e.target.value })} /></label>
                <label>Status<select value={String(form.active)} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}><option value="true">Active</option><option value="false">Inactive</option></select></label>
                <label className="full-width">Description<textarea rows="3" value={form.description || ""} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
                <div className="form-actions full-width"><button type="button" onClick={() => setModal(null)}>Cancel</button><button className="primary-btn" disabled={saving}>{saving ? "Saving..." : "Save Department"}</button></div>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default Departments;