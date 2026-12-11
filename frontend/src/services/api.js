
import axios from "axios";

const API = axios.create({
    baseURL: "http://localhost:8080/api",
});

export const getDepartments = () => API.get("/departments");
export const getEmployees = () => API.get("/employees");
export const getTasks = () => API.get("/tasks");
export const getAnalytics = () => API.get("/analytics");

export const createDepartment = (data) =>
    API.post("/departments", data);

export const createEmployee = (data) =>
    API.post("/employees", data);

export const createTask = (data) =>
    API.post("/tasks", data);

export const updateDepartment = (id, data) =>
    API.put(`/departments/${id}`, data);

export const deleteDepartment = (id) =>
    API.delete(`/departments/${id}`);

export const updateEmployee = (id, data) =>
    API.put(`/employees/${id}`, data);

export const deleteEmployee = (id) =>
    API.delete(`/employees/${id}`);

export const updateTask = (id, data) =>
    API.put(`/tasks/${id}`, data);

export const deleteTask = (id) =>
    API.delete(`/tasks/${id}`);

export const updateTaskStatus = (id, data) =>
    API.patch(`/tasks/${id}/status`, data);

// ─── AI Answer (stateless — chunks retrieved browser-side) ──────────────────

export const askQuestion = (question, chunks) =>
    API.post("/ai/answer", { question, chunks });

export default API;
