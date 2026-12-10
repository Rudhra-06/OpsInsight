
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

// ─── RAG / Knowledge Assistant APIs ──────────────────────────────────────────

export const uploadDocument = (formData) =>
    API.post("/documents/upload", formData, {
        headers: { "Content-Type": "multipart/form-data" },
    });

export const getDocuments = () => API.get("/documents");

export const getDocumentStatus = (id) => API.get(`/documents/${id}`);

export const deleteDocument = (id) => API.delete(`/documents/${id}`);

export const sendChatMessage = (question, sessionId) =>
    API.post("/rag/chat", { question, sessionId });

export const clearConversation = (sessionId) =>
    API.delete(`/rag/history/${sessionId}`);

export default API;
