
import axios from "axios";

const API = axios.create({
    baseURL: "http://localhost:8080/api",
});

export const getDepartments = () => API.get("/departments");
export const getEmployees = () => API.get("/employees");
export const getTasks = () => API.get("/tasks");

export const createDepartment = (data) =>
    API.post("/departments", data);

export const createEmployee = (data) =>
    API.post("/employees", data);

export const createTask = (data) =>
    API.post("/tasks", data);

export const updateTaskStatus = (id, data) =>
    API.patch(`/tasks/${id}/status`, data);

// ─── AI Answer (stateless — chunks retrieved browser-side) ──────────────────

export const askQuestion = (question, chunks) =>
    API.post("/ai/answer", { question, chunks });

export default API;
