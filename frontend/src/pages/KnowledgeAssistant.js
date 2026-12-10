import React, { useState, useEffect, useRef, useCallback } from "react";
import {
    Bot,
    Upload,
    FileText,
    Trash2,
    Send,
    RotateCcw,
    BookOpen,
    AlertCircle,
    FileSearch,
} from "lucide-react";
import {
    uploadDocument,
    getDocuments,
    deleteDocument,
    sendChatMessage,
    clearConversation,
} from "../services/api";
import "../styles/KnowledgeAssistant.css";

// ─── Helpers ──────────────────────────────────────────────────────────────────

function formatFileSize(bytes) {
    if (bytes < 1024) return bytes + " B";
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + " KB";
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
}

function getDocExtension(fileName) {
    if (!fileName) return "DOC";
    const ext = fileName.split(".").pop().toLowerCase();
    if (ext === "pdf") return "pdf";
    if (ext === "docx" || ext === "doc") return "docx";
    return "txt";
}

function formatTime(date) {
    return date.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
}

/**
 * Very basic markdown-ish renderer:
 * converts **bold** to <strong>, *italic* to <em>, and \n to <br/>.
 */
function RenderMarkdown({ text }) {
    const lines = text.split("\n");
    return (
        <span>
            {lines.map((line, li) => {
                // Split by **bold** and *italic*
                const parts = line.split(/(\*\*[^*]+\*\*|\*[^*]+\*)/g);
                return (
                    <React.Fragment key={li}>
                        {parts.map((part, pi) => {
                            if (part.startsWith("**") && part.endsWith("**")) {
                                return <strong key={pi}>{part.slice(2, -2)}</strong>;
                            }
                            if (part.startsWith("*") && part.endsWith("*")) {
                                return <em key={pi}>{part.slice(1, -1)}</em>;
                            }
                            return <span key={pi}>{part}</span>;
                        })}
                        {li < lines.length - 1 && <br />}
                    </React.Fragment>
                );
            })}
        </span>
    );
}

// ─── Sub-components ───────────────────────────────────────────────────────────

function DocIcon({ fileName }) {
    const ext = getDocExtension(fileName);
    return (
        <div className={`ka-doc-icon ${ext}`}>
            {ext.toUpperCase().slice(0, 3)}
        </div>
    );
}

function DocumentList({ documents, onDelete, loading }) {
    if (loading) {
        return <p className="ka-empty-docs">Loading documents…</p>;
    }
    if (documents.length === 0) {
        return (
            <p className="ka-empty-docs">
                No documents yet. Upload PDF, DOCX, or TXT files above.
            </p>
        );
    }
    return (
        <div className="ka-doc-list">
            {documents.map((doc) => (
                <div key={doc.id} className="ka-doc-item">
                    <DocIcon fileName={doc.originalFileName} />
                    <div className="ka-doc-info">
                        <div className="ka-doc-name" title={doc.originalFileName}>
                            {doc.originalFileName}
                        </div>
                        <div className="ka-doc-meta">
                            {formatFileSize(doc.fileSize)}
                            {doc.chunkCount > 0 && ` · ${doc.chunkCount} chunks`}
                        </div>
                        <span className={`ka-doc-status ${doc.status.toLowerCase()}`}>
                            {doc.status === "READY"
                                ? "Ready"
                                : doc.status === "PROCESSING"
                                ? "Processing…"
                                : doc.status === "PENDING"
                                ? "Pending"
                                : "Failed"}
                        </span>
                    </div>
                    <button
                        className="ka-doc-delete"
                        onClick={() => onDelete(doc.id)}
                        title="Delete document"
                    >
                        <Trash2 size={14} />
                    </button>
                </div>
            ))}
        </div>
    );
}

function UploadZone({ onUpload, uploading }) {
    const [dragOver, setDragOver] = useState(false);
    const [uploadError, setUploadError] = useState(null);
    const inputRef = useRef(null);

    const handleFiles = async (files) => {
        if (!files || files.length === 0) return;
        const file = files[0];
        setUploadError(null);
        try {
            await onUpload(file);
        } catch (err) {
            const msg =
                err.response?.data?.error ||
                err.message ||
                "Upload failed. Please try again.";
            setUploadError(msg);
        }
    };

    return (
        <div>
            <div
                className={`ka-upload-zone ${dragOver ? "drag-over" : ""}`}
                onDragOver={(e) => { e.preventDefault(); setDragOver(true); }}
                onDragLeave={() => setDragOver(false)}
                onDrop={(e) => {
                    e.preventDefault();
                    setDragOver(false);
                    handleFiles(e.dataTransfer.files);
                }}
            >
                <input
                    ref={inputRef}
                    type="file"
                    accept=".pdf,.docx,.doc,.txt"
                    onChange={(e) => handleFiles(e.target.files)}
                    disabled={uploading}
                />
                <div className="ka-upload-icon">
                    <Upload size={20} />
                </div>
                <p>Drag &amp; drop a file here, or</p>
                <span>Supports PDF, DOCX, TXT — max 20 MB</span>
                <br />
                <button
                    className="ka-upload-btn"
                    onClick={(e) => { e.stopPropagation(); inputRef.current?.click(); }}
                    disabled={uploading}
                >
                    <Upload size={13} />
                    {uploading ? "Uploading…" : "Choose File"}
                </button>
                {uploading && (
                    <div className="ka-upload-progress">
                        <div className="ka-upload-progress-bar" />
                    </div>
                )}
            </div>
            {uploadError && (
                <div className="ka-error-banner" style={{ margin: "8px 0 0" }}>
                    <AlertCircle size={14} />
                    {uploadError}
                </div>
            )}
        </div>
    );
}

// ─── Main Page ────────────────────────────────────────────────────────────────

function KnowledgeAssistant() {
    // Session ID: generated once per browser session
    const [sessionId] = useState(() => {
        const stored = sessionStorage.getItem("rag-session-id");
        if (stored) return stored;
        const id = crypto.randomUUID();
        sessionStorage.setItem("rag-session-id", id);
        return id;
    });

    // Document state
    const [documents, setDocuments] = useState([]);
    const [docsLoading, setDocsLoading] = useState(true);
    const [uploading, setUploading] = useState(false);

    // Chat state
    const [messages, setMessages] = useState([]); // { role: 'user'|'ai', text, sources, time }
    const [inputText, setInputText] = useState("");
    const [chatLoading, setChatLoading] = useState(false);
    const [chatError, setChatError] = useState(null);

    const messagesEndRef = useRef(null);
    const textareaRef = useRef(null);

    // ─── Auto-scroll to bottom of chat ───────────────────────────────────────
    useEffect(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }, [messages, chatLoading]);

    // ─── Load document list on mount ──────────────────────────────────────────
    const fetchDocuments = useCallback(async () => {
        try {
            const res = await getDocuments();
            setDocuments(res.data);
        } catch (err) {
            console.error("Failed to load documents:", err);
        } finally {
            setDocsLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchDocuments();
    }, [fetchDocuments]);

    // Poll status of PENDING/PROCESSING documents every 3 seconds
    useEffect(() => {
        const hasPending = documents.some(
            (d) => d.status === "PENDING" || d.status === "PROCESSING"
        );
        if (!hasPending) return;
        const timer = setInterval(fetchDocuments, 3000);
        return () => clearInterval(timer);
    }, [documents, fetchDocuments]);

    // ─── Upload ───────────────────────────────────────────────────────────────
    const handleUpload = async (file) => {
        setUploading(true);
        try {
            const formData = new FormData();
            formData.append("file", file);
            const res = await uploadDocument(formData);
            setDocuments((prev) => [res.data, ...prev]);
        } finally {
            setUploading(false);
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
        setMessages((prev) => [
            ...prev,
            { role: "user", text: question, time: new Date() },
        ]);
        setChatLoading(true);

        try {
            const res = await sendChatMessage(question, sessionId);
            const { answer, sources } = res.data;
            setMessages((prev) => [
                ...prev,
                { role: "ai", text: answer, sources: sources || [], time: new Date() },
            ]);
        } catch (err) {
            const errMsg =
                err.response?.data?.error ||
                "An error occurred. Please try again.";
            setChatError(errMsg);
            setMessages((prev) => [
                ...prev,
                {
                    role: "ai",
                    text: "Sorry, I encountered an error. Please try again.",
                    sources: [],
                    time: new Date(),
                    isError: true,
                },
            ]);
        } finally {
            setChatLoading(false);
        }
    };

    // ─── Clear conversation ───────────────────────────────────────────────────
    const handleClear = async () => {
        try {
            await clearConversation(sessionId);
        } catch (err) {
            console.error("Failed to clear session on server:", err);
        }
        setMessages([]);
        setChatError(null);
    };

    // ─── Keyboard handler for textarea ────────────────────────────────────────
    const handleKeyDown = (e) => {
        if (e.key === "Enter" && !e.shiftKey) {
            e.preventDefault();
            handleSend();
        }
    };

    // ─── Auto-resize textarea ─────────────────────────────────────────────────
    const handleInputChange = (e) => {
        setInputText(e.target.value);
        const ta = e.target;
        ta.style.height = "auto";
        ta.style.height = Math.min(ta.scrollHeight, 120) + "px";
    };

    return (
        <div className="dashboard-content">
            <div className="welcome-section">
                <div>
                    <h1>AI Knowledge Assistant</h1>
                    <p>Upload business documents and ask questions — answers drawn directly from your content.</p>
                </div>
            </div>

            <div className="ka-layout">
                {/* ─── Left Panel: Documents ─────────────────────────────── */}
                <div className="ka-docs-panel">
                    {/* Upload area */}
                    <div className="ka-panel-card">
                        <div className="ka-panel-title">
                            <Upload size={15} />
                            Upload Documents
                        </div>
                        <UploadZone onUpload={handleUpload} uploading={uploading} />
                    </div>

                    {/* Document list */}
                    <div className="ka-panel-card">
                        <div className="ka-panel-title">
                            <FileText size={15} />
                            Uploaded Documents
                            <span
                                style={{
                                    marginLeft: "auto",
                                    background: "#edf0ff",
                                    color: "#657bd0",
                                    borderRadius: "20px",
                                    padding: "2px 8px",
                                    fontSize: "10px",
                                    fontWeight: 700,
                                }}
                            >
                                {documents.length}
                            </span>
                        </div>
                        <DocumentList
                            documents={documents}
                            onDelete={handleDeleteDoc}
                            loading={docsLoading}
                        />
                    </div>

                    {/* Info card */}
                    <div className="ka-panel-card" style={{ background: "#edf0ff", border: "none" }}>
                        <div className="ka-panel-title" style={{ color: "#657bd0", marginBottom: 8 }}>
                            <BookOpen size={15} />
                            How It Works
                        </div>
                        <p style={{ fontSize: 11, color: "#7487db", lineHeight: 1.7 }}>
                            Documents are split into semantic chunks, embedded, and stored. When
                            you ask a question, the most relevant chunks are retrieved and passed
                            to the AI to generate an accurate, cited answer.
                        </p>
                    </div>
                </div>

                {/* ─── Right Panel: Chat ─────────────────────────────────── */}
                <div className="ka-chat-panel">
                    {/* Chat header */}
                    <div className="ka-chat-header">
                        <div className="ka-chat-header-left">
                            <div className="ka-chat-avatar">
                                <Bot size={20} />
                            </div>
                            <div>
                                <h3>OpsInsight Assistant</h3>
                                <p>Ask questions about your uploaded documents</p>
                            </div>
                        </div>
                        {messages.length > 0 && (
                            <button className="ka-clear-btn" onClick={handleClear}>
                                <RotateCcw size={13} />
                                Clear Chat
                            </button>
                        )}
                    </div>

                    {/* Messages */}
                    <div className="ka-chat-messages">
                        {messages.length === 0 ? (
                            <div className="ka-welcome">
                                <div className="ka-welcome-icon">
                                    <FileSearch size={26} />
                                </div>
                                <h3>Ask me anything</h3>
                                <p>
                                    Upload documents on the left, then type your question below.
                                    I will search through your documents and provide answers with
                                    source citations.
                                </p>
                            </div>
                        ) : (
                            messages.map((msg, idx) => (
                                <div key={idx} className={`ka-message ${msg.role}`}>
                                    <div className="ka-msg-avatar">
                                        {msg.role === "ai" ? (
                                            <Bot size={16} />
                                        ) : (
                                            "A"
                                        )}
                                    </div>
                                    <div className="ka-msg-body">
                                        <div className="ka-msg-bubble">
                                            <RenderMarkdown text={msg.text} />
                                        </div>
                                        {/* Source citations */}
                                        {msg.role === "ai" &&
                                            msg.sources &&
                                            msg.sources.length > 0 && (
                                                <div className="ka-sources">
                                                    <div className="ka-sources-label">Sources</div>
                                                    {/* Deduplicate by documentId */}
                                                    {[
                                                        ...new Map(
                                                            msg.sources.map((s) => [s.documentId, s])
                                                        ).values(),
                                                    ].map((src, si) => (
                                                        <div key={si} className="ka-source-chip">
                                                            <FileText size={10} />
                                                            {src.fileName}
                                                            {src.pageNumber != null &&
                                                                ` · p.${src.pageNumber}`}
                                                        </div>
                                                    ))}
                                                </div>
                                            )}
                                        <div className="ka-msg-time">
                                            {formatTime(msg.time)}
                                        </div>
                                    </div>
                                </div>
                            ))
                        )}

                        {/* Typing indicator */}
                        {chatLoading && (
                            <div className="ka-message ai">
                                <div className="ka-msg-avatar">
                                    <Bot size={16} />
                                </div>
                                <div className="ka-typing">
                                    <div className="ka-typing-dot" />
                                    <div className="ka-typing-dot" />
                                    <div className="ka-typing-dot" />
                                </div>
                            </div>
                        )}

                        <div ref={messagesEndRef} />
                    </div>

                    {/* Error banner */}
                    {chatError && (
                        <div className="ka-error-banner">
                            <AlertCircle size={14} />
                            {chatError}
                        </div>
                    )}

                    {/* Input area */}
                    <div className="ka-chat-input-area">
                        <div className="ka-input-wrapper">
                            <textarea
                                ref={textareaRef}
                                rows={1}
                                placeholder="Ask a question about your documents… (Enter to send)"
                                value={inputText}
                                onChange={handleInputChange}
                                onKeyDown={handleKeyDown}
                                disabled={chatLoading}
                            />
                        </div>
                        <button
                            className="ka-send-btn"
                            onClick={handleSend}
                            disabled={!inputText.trim() || chatLoading}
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
