import React, { useState, useEffect, useRef, useCallback } from "react";
import {
    Bot, Upload, FileText, Trash2, Send, RotateCcw,
    BookOpen, AlertCircle, FileSearch,
} from "lucide-react";
import { askQuestion } from "../services/api";
import {
    saveDocument, getDocuments, deleteDocument,
    saveChunks, getAllChunks, deleteChunksByDocumentId,
    saveMessage, getConversation, clearConversation,
} from "../services/indexedDbService";
import { extractPdfText, chunkPages, retrieveChunks } from "../services/pdfService";
import "../styles/KnowledgeAssistant.css";

// ─── Helpers ──────────────────────────────────────────────────────────────────

function formatFileSize(bytes) {
    if (bytes < 1024) return bytes + " B";
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + " KB";
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
}

function formatTime(date) {
    return new Date(date).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

function RenderMarkdown({ text }) {
    const lines = text.split("\n");
    return (
        <span>
            {lines.map((line, li) => {
                const parts = line.split(/(\*\*[^*]+\*\*|\*[^*]+\*)/g);
                return (
                    <React.Fragment key={li}>
                        {parts.map((part, pi) => {
                            if (part.startsWith("**") && part.endsWith("**"))
                                return <strong key={pi}>{part.slice(2, -2)}</strong>;
                            if (part.startsWith("*") && part.endsWith("*"))
                                return <em key={pi}>{part.slice(1, -1)}</em>;
                            return <span key={pi}>{part}</span>;
                        })}
                        {li < lines.length - 1 && <br />}
                    </React.Fragment>
                );
            })}
        </span>
    );
}

// ─── Upload Zone ──────────────────────────────────────────────────────────────

function UploadZone({ onUpload, uploading, progress }) {
    const [dragOver, setDragOver] = useState(false);
    const [uploadError, setUploadError] = useState(null);
    const inputRef = useRef(null);

    const handleFiles = async (files) => {
        if (!files || files.length === 0) return;
        const file = files[0];
        setUploadError(null);

        if (file.type !== "application/pdf") {
            setUploadError("Only PDF files are supported.");
            return;
        }
        if (file.size > 20 * 1024 * 1024) {
            setUploadError("File exceeds the 20 MB limit.");
            return;
        }

        try {
            await onUpload(file);
        } catch (err) {
            setUploadError(err.message || "Upload failed. Please try again.");
        }
    };

    return (
        <div>
            <div
                className={`ka-upload-zone ${dragOver ? "drag-over" : ""}`}
                onDragOver={(e) => { e.preventDefault(); setDragOver(true); }}
                onDragLeave={() => setDragOver(false)}
                onDrop={(e) => { e.preventDefault(); setDragOver(false); handleFiles(e.dataTransfer.files); }}
            >
                <input
                    ref={inputRef}
                    type="file"
                    accept=".pdf"
                    onChange={(e) => handleFiles(e.target.files)}
                    disabled={uploading}
                />
                <div className="ka-upload-icon"><Upload size={20} /></div>
                <p>Drag &amp; drop a PDF here, or</p>
                <span>PDF only — max 20 MB</span>
                <br />
                <button
                    className="ka-upload-btn"
                    onClick={(e) => { e.stopPropagation(); inputRef.current?.click(); }}
                    disabled={uploading}
                >
                    <Upload size={13} />
                    {uploading ? "Processing…" : "Choose PDF"}
                </button>
                {uploading && (
                    <div className="ka-upload-progress">
                        <div
                            className="ka-upload-progress-bar"
                            style={progress != null ? { width: `${progress}%`, animation: "none" } : {}}
                        />
                    </div>
                )}
            </div>
            {uploadError && (
                <div className="ka-error-banner" style={{ margin: "8px 0 0" }}>
                    <AlertCircle size={14} />{uploadError}
                </div>
            )}
        </div>
    );
}

// ─── Document List ────────────────────────────────────────────────────────────

function DocumentList({ documents, onDelete, loading }) {
    if (loading) return <p className="ka-empty-docs">Loading documents…</p>;
    if (!documents.length)
        return <p className="ka-empty-docs">No documents yet. Upload a PDF above.</p>;

    return (
        <div className="ka-doc-list">
            {documents.map((doc) => (
                <div key={doc.id} className="ka-doc-item">
                    <div className="ka-doc-icon pdf">PDF</div>
                    <div className="ka-doc-info">
                        <div className="ka-doc-name" title={doc.name}>{doc.name}</div>
                        <div className="ka-doc-meta">
                            {formatFileSize(doc.size)}
                            {doc.pageCount ? ` · ${doc.pageCount} pages` : ""}
                            {doc.chunkCount ? ` · ${doc.chunkCount} chunks` : ""}
                        </div>
                        <span className={`ka-doc-status ${doc.status.toLowerCase()}`}>
                            {doc.status === "READY" ? "Ready"
                                : doc.status === "PROCESSING" ? "Processing…"
                                : doc.status === "FAILED" ? "Failed"
                                : "Pending"}
                        </span>
                        {doc.status === "FAILED" && doc.errorMessage && (
                            <div style={{ fontSize: 10, color: "#d26767", marginTop: 3 }}>
                                {doc.errorMessage}
                            </div>
                        )}
                    </div>
                    <button className="ka-doc-delete" onClick={() => onDelete(doc.id)} title="Delete document">
                        <Trash2 size={14} />
                    </button>
                </div>
            ))}
        </div>
    );
}

// ─── Main Page ────────────────────────────────────────────────────────────────

function KnowledgeAssistant() {
    const [documents, setDocuments] = useState([]);
    const [docsLoading, setDocsLoading] = useState(true);
    const [uploading, setUploading] = useState(false);
    const [uploadProgress, setUploadProgress] = useState(null);

    const [messages, setMessages] = useState([]);
    const [inputText, setInputText] = useState("");
    const [chatLoading, setChatLoading] = useState(false);
    const [chatError, setChatError] = useState(null);

    const messagesEndRef = useRef(null);

    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }, [messages, chatLoading]);

    // Load documents and conversation from IndexedDB on mount
    const loadState = useCallback(async () => {
        try {
            const [docs, msgs] = await Promise.all([getDocuments(), getConversation()]);
            setDocuments(docs.sort((a, b) => b.uploadedAt - a.uploadedAt));
            setMessages(msgs);
        } catch (err) {
            console.error("Failed to load state from IndexedDB:", err);
        } finally {
            setDocsLoading(false);
        }
    }, []);

    useEffect(() => { loadState(); }, [loadState]);

    // ─── Upload ───────────────────────────────────────────────────────────────

    const handleUpload = async (file) => {
        // Duplicate check
        const existing = documents.find((d) => d.name === file.name && d.size === file.size);
        if (existing) throw new Error(`"${file.name}" is already uploaded.`);

        setUploading(true);
        setUploadProgress(10);

        const id = crypto.randomUUID();
        const doc = {
            id,
            name: file.name,
            size: file.size,
            status: "PROCESSING",
            uploadedAt: Date.now(),
            pageCount: null,
            chunkCount: null,
            errorMessage: null,
            // Store the PDF binary in IndexedDB (not localStorage)
            fileData: await file.arrayBuffer(),
        };

        await saveDocument(doc);
        setDocuments((prev) => [doc, ...prev]);
        setUploadProgress(25);

        try {
            const { pages, pageCount } = await extractPdfText(file);
            setUploadProgress(60);

            const chunks = chunkPages(pages, id, file.name);
            setUploadProgress(80);

            await saveChunks(chunks);
            setUploadProgress(95);

            const updated = {
                ...doc,
                status: "READY",
                pageCount,
                chunkCount: chunks.length,
                fileData: doc.fileData,
            };
            await saveDocument(updated);
            setDocuments((prev) => prev.map((d) => (d.id === id ? updated : d)));
        } catch (err) {
            const failed = { ...doc, status: "FAILED", errorMessage: err.message };
            await saveDocument(failed);
            await deleteChunksByDocumentId(id);
            setDocuments((prev) => prev.map((d) => (d.id === id ? failed : d)));
            throw err;
        } finally {
            setUploading(false);
            setUploadProgress(null);
        }
    };

    // ─── Delete document ──────────────────────────────────────────────────────

    const handleDeleteDoc = async (id) => {
        try {
            await deleteDocument(id);
            setDocuments((prev) => prev.filter((d) => d.id !== id));
        } catch (err) {
            console.error("Failed to delete document:", err);
        }
    };

    // ─── Send message ─────────────────────────────────────────────────────────

    const handleSend = async () => {
        const question = inputText.trim();
        if (!question || chatLoading) return;

        setInputText("");
        setChatError(null);

        const userMsg = { role: "user", text: question, time: Date.now() };
        setMessages((prev) => [...prev, userMsg]);
        await saveMessage(userMsg);
        setChatLoading(true);

        try {
            // Retrieve relevant chunks via BM25
            const allChunks = await getAllChunks();
            const relevant = retrieveChunks(question, allChunks);

            if (!relevant.length) {
                const noCtxMsg = {
                    role: "ai",
                    text: "I could not find relevant information in the uploaded documents to answer this question. Please upload documents that contain the relevant content.",
                    sources: [],
                    time: Date.now(),
                };
                setMessages((prev) => [...prev, noCtxMsg]);
                await saveMessage(noCtxMsg);
                return;
            }

            const res = await askQuestion(
                question,
                relevant.map((c) => ({
                    text: c.text,
                    documentName: c.documentName,
                    pageNumber: c.pageNumber,
                }))
            );

            // Deduplicate sources by documentId+pageNumber
            const seen = new Set();
            const sources = relevant
                .filter((c) => {
                    const key = `${c.documentId}:${c.pageNumber}`;
                    if (seen.has(key)) return false;
                    seen.add(key);
                    return true;
                })
                .map((c) => ({ documentId: c.documentId, fileName: c.documentName, pageNumber: c.pageNumber }));

            const aiMsg = {
                role: "ai",
                text: res.data.answer,
                sources,
                time: Date.now(),
            };
            setMessages((prev) => [...prev, aiMsg]);
            await saveMessage(aiMsg);
        } catch (err) {
            const errText =
                err.response?.data?.error ||
                (err.code === "ERR_NETWORK"
                    ? "Cannot reach the backend. Make sure the Spring Boot server is running on port 8080."
                    : "An error occurred while generating the answer. Please try again.");
            setChatError(errText);
            const errMsg = { role: "ai", text: errText, sources: [], time: Date.now(), isError: true };
            setMessages((prev) => [...prev, errMsg]);
            await saveMessage(errMsg);
        } finally {
            setChatLoading(false);
        }
    };

    // ─── Clear conversation ───────────────────────────────────────────────────

    const handleClear = async () => {
        await clearConversation();
        setMessages([]);
        setChatError(null);
    };

    const handleKeyDown = (e) => {
        if (e.key === "Enter" && !e.shiftKey) { e.preventDefault(); handleSend(); }
    };

    const handleInputChange = (e) => {
        setInputText(e.target.value);
        const ta = e.target;
        ta.style.height = "auto";
        ta.style.height = Math.min(ta.scrollHeight, 120) + "px";
    };

    const readyDocs = documents.filter((d) => d.status === "READY");

    return (
        <div className="dashboard-content">
            <div className="welcome-section">
                <div>
                    <h1>AI Knowledge Assistant</h1>
                    <p>Upload PDF documents and ask questions — answers drawn directly from your content.</p>
                </div>
            </div>

            <div className="ka-layout">
                {/* ─── Left Panel ─────────────────────────────────────────── */}
                <div className="ka-docs-panel">
                    <div className="ka-panel-card">
                        <div className="ka-panel-title"><Upload size={15} />Upload Documents</div>
                        <UploadZone onUpload={handleUpload} uploading={uploading} progress={uploadProgress} />
                    </div>

                    <div className="ka-panel-card">
                        <div className="ka-panel-title">
                            <FileText size={15} />Uploaded Documents
                            <span style={{ marginLeft: "auto", background: "#edf0ff", color: "#657bd0", borderRadius: "20px", padding: "2px 8px", fontSize: "10px", fontWeight: 700 }}>
                                {documents.length}
                            </span>
                        </div>
                        <DocumentList documents={documents} onDelete={handleDeleteDoc} loading={docsLoading} />
                    </div>

                    <div className="ka-panel-card" style={{ background: "#edf0ff", border: "none" }}>
                        <div className="ka-panel-title" style={{ color: "#657bd0", marginBottom: 8 }}>
                            <BookOpen size={15} />How It Works
                        </div>
                        <p style={{ fontSize: 11, color: "#7487db", lineHeight: 1.7 }}>
                            PDFs are processed entirely in your browser using PDF.js. Text is extracted,
                            split into chunks, and stored in IndexedDB. When you ask a question, relevant
                            chunks are found using BM25 ranking and sent to Gemini for an answer.
                            Your documents never leave your browser except as text context for AI generation.
                        </p>
                    </div>
                </div>

                {/* ─── Right Panel: Chat ───────────────────────────────────── */}
                <div className="ka-chat-panel">
                    <div className="ka-chat-header">
                        <div className="ka-chat-header-left">
                            <div className="ka-chat-avatar"><Bot size={20} /></div>
                            <div>
                                <h3>OpsInsight Assistant</h3>
                                <p>
                                    {readyDocs.length === 0
                                        ? "Upload a PDF to get started"
                                        : `${readyDocs.length} document${readyDocs.length > 1 ? "s" : ""} ready`}
                                </p>
                            </div>
                        </div>
                        {messages.length > 0 && (
                            <button className="ka-clear-btn" onClick={handleClear}>
                                <RotateCcw size={13} />Clear Chat
                            </button>
                        )}
                    </div>

                    <div className="ka-chat-messages">
                        {messages.length === 0 ? (
                            <div className="ka-welcome">
                                <div className="ka-welcome-icon"><FileSearch size={26} /></div>
                                <h3>Ask me anything</h3>
                                <p>Upload PDFs on the left, then type your question below. I will search through your documents and provide answers with source citations.</p>
                            </div>
                        ) : (
                            messages.map((msg, idx) => (
                                <div key={idx} className={`ka-message ${msg.role}`}>
                                    <div className="ka-msg-avatar">
                                        {msg.role === "ai" ? <Bot size={16} /> : "A"}
                                    </div>
                                    <div className="ka-msg-body">
                                        <div className="ka-msg-bubble">
                                            <RenderMarkdown text={msg.text} />
                                        </div>
                                        {msg.role === "ai" && msg.sources?.length > 0 && (
                                            <div className="ka-sources">
                                                <div className="ka-sources-label">Sources</div>
                                                {msg.sources.map((src, si) => (
                                                    <div key={si} className="ka-source-chip">
                                                        <FileText size={10} />
                                                        {src.fileName}{src.pageNumber != null ? ` · p.${src.pageNumber}` : ""}
                                                    </div>
                                                ))}
                                            </div>
                                        )}
                                        <div className="ka-msg-time">{formatTime(msg.time)}</div>
                                    </div>
                                </div>
                            ))
                        )}

                        {chatLoading && (
                            <div className="ka-message ai">
                                <div className="ka-msg-avatar"><Bot size={16} /></div>
                                <div className="ka-typing">
                                    <div className="ka-typing-dot" />
                                    <div className="ka-typing-dot" />
                                    <div className="ka-typing-dot" />
                                </div>
                            </div>
                        )}
                        <div ref={messagesEndRef} />
                    </div>

                    {chatError && (
                        <div className="ka-error-banner">
                            <AlertCircle size={14} />{chatError}
                        </div>
                    )}

                    <div className="ka-chat-input-area">
                        <div className="ka-input-wrapper">
                            <textarea
                                rows={1}
                                placeholder={
                                    readyDocs.length === 0
                                        ? "Upload a PDF first…"
                                        : "Ask a question about your documents… (Enter to send)"
                                }
                                value={inputText}
                                onChange={handleInputChange}
                                onKeyDown={handleKeyDown}
                                disabled={chatLoading || readyDocs.length === 0}
                            />
                        </div>
                        <button
                            className="ka-send-btn"
                            onClick={handleSend}
                            disabled={!inputText.trim() || chatLoading || readyDocs.length === 0}
                            title="Send message"
                        >
                            <Send size={16} />
                        </button>
                    </div>
                </div>
            </div>
        </div>
    );
}

export default KnowledgeAssistant;
