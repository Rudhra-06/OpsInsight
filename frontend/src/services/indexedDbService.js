/**
 * IndexedDB storage service for the Knowledge Assistant.
 * Stores: documents (metadata + PDF file), chunks, conversations.
 */

const DB_NAME = "opsinsight-ka";
const DB_VERSION = 1;

function openDb() {
    return new Promise((resolve, reject) => {
        const req = indexedDB.open(DB_NAME, DB_VERSION);
        req.onupgradeneeded = (e) => {
            const db = e.target.result;
            if (!db.objectStoreNames.contains("documents")) {
                const docs = db.createObjectStore("documents", { keyPath: "id" });
                docs.createIndex("name", "name", { unique: false });
            }
            if (!db.objectStoreNames.contains("chunks")) {
                const chunks = db.createObjectStore("chunks", {
                    keyPath: "id",
                    autoIncrement: true,
                });
                chunks.createIndex("documentId", "documentId", { unique: false });
            }
            if (!db.objectStoreNames.contains("conversations")) {
                db.createObjectStore("conversations", {
                    keyPath: "id",
                    autoIncrement: true,
                });
            }
        };
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
    });
}

function tx(db, stores, mode, fn) {
    return new Promise((resolve, reject) => {
        const t = db.transaction(stores, mode);
        t.onerror = () => reject(t.error);
        resolve(fn(t));
    });
}

function reqPromise(req) {
    return new Promise((resolve, reject) => {
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
    });
}

// ─── Documents ────────────────────────────────────────────────────────────────

export async function saveDocument(doc) {
    const db = await openDb();
    return tx(db, ["documents"], "readwrite", (t) =>
        reqPromise(t.objectStore("documents").put(doc))
    );
}

export async function getDocuments() {
    const db = await openDb();
    return tx(db, ["documents"], "readonly", (t) =>
        reqPromise(t.objectStore("documents").getAll())
    );
}

export async function getDocumentById(id) {
    const db = await openDb();
    return tx(db, ["documents"], "readonly", (t) =>
        reqPromise(t.objectStore("documents").get(id))
    );
}

export async function updateDocumentStatus(id, status, extra = {}) {
    const db = await openDb();
    const doc = await tx(db, ["documents"], "readonly", (t) =>
        reqPromise(t.objectStore("documents").get(id))
    );
    if (!doc) throw new Error(`Document ${id} not found`);
    const updated = { ...doc, status, ...extra };
    return tx(db, ["documents"], "readwrite", (t) =>
        reqPromise(t.objectStore("documents").put(updated))
    );
}

export async function deleteDocument(id) {
    const db = await openDb();
    // Delete chunks first, then document
    await deleteChunksByDocumentId(id);
    return tx(db, ["documents"], "readwrite", (t) =>
        reqPromise(t.objectStore("documents").delete(id))
    );
}

// ─── Chunks ───────────────────────────────────────────────────────────────────

export async function saveChunks(chunks) {
    if (!chunks.length) return;
    const db = await openDb();
    return new Promise((resolve, reject) => {
        const t = db.transaction(["chunks"], "readwrite");
        t.oncomplete = resolve;
        t.onerror = () => reject(t.error);
        const store = t.objectStore("chunks");
        for (const chunk of chunks) store.put(chunk);
    });
}

export async function getChunksByDocumentId(documentId) {
    const db = await openDb();
    return tx(db, ["chunks"], "readonly", (t) =>
        reqPromise(t.objectStore("chunks").index("documentId").getAll(documentId))
    );
}

export async function getAllChunks() {
    const db = await openDb();
    return tx(db, ["chunks"], "readonly", (t) =>
        reqPromise(t.objectStore("chunks").getAll())
    );
}

export async function deleteChunksByDocumentId(documentId) {
    const db = await openDb();
    const chunks = await tx(db, ["chunks"], "readonly", (t) =>
        reqPromise(t.objectStore("chunks").index("documentId").getAll(documentId))
    );
    if (!chunks.length) return;
    return new Promise((resolve, reject) => {
        const t = db.transaction(["chunks"], "readwrite");
        t.oncomplete = resolve;
        t.onerror = () => reject(t.error);
        const store = t.objectStore("chunks");
        for (const c of chunks) store.delete(c.id);
    });
}

// ─── Conversations ────────────────────────────────────────────────────────────

export async function saveMessage(message) {
    const db = await openDb();
    return tx(db, ["conversations"], "readwrite", (t) =>
        reqPromise(t.objectStore("conversations").add(message))
    );
}

export async function getConversation() {
    const db = await openDb();
    return tx(db, ["conversations"], "readonly", (t) =>
        reqPromise(t.objectStore("conversations").getAll())
    );
}

export async function clearConversation() {
    const db = await openDb();
    return tx(db, ["conversations"], "readwrite", (t) =>
        reqPromise(t.objectStore("conversations").clear())
    );
}
