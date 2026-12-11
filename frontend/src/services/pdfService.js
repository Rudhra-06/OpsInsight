/**
 * Browser-side PDF extraction, chunking, and BM25 retrieval.
 */

import * as pdfjsLib from "pdfjs-dist";

// Point the worker at the bundled worker file
pdfjsLib.GlobalWorkerOptions.workerSrc = `${process.env.PUBLIC_URL}/pdf.worker.min.mjs`;

const CHUNK_SIZE = 800;
const CHUNK_OVERLAP = 120;
const TOP_K = 5;

// ─── PDF Extraction ───────────────────────────────────────────────────────────

/**
 * Extract text from a PDF File object.
 * Returns { pages: [{pageNumber, text}], totalChars, pageCount }
 * Throws descriptive errors for password-protected, corrupted, or empty PDFs.
 */
export async function extractPdfText(file) {
    let arrayBuffer;
    try {
        arrayBuffer = await file.arrayBuffer();
    } catch {
        throw new Error("Could not read the file. It may be corrupted.");
    }

    let pdf;
    try {
        pdf = await pdfjsLib.getDocument({ data: arrayBuffer }).promise;
    } catch (err) {
        const msg = err?.message ?? "";
        if (msg.includes("password")) {
            throw new Error(
                "This PDF is password-protected. Please remove the password and re-upload."
            );
        }
        throw new Error(
            "Could not open the PDF. The file may be corrupted or in an unsupported format."
        );
    }

    const pageCount = pdf.numPages;
    const pages = [];

    for (let i = 1; i <= pageCount; i++) {
        const page = await pdf.getPage(i);
        const content = await page.getTextContent();
        const text = content.items.map((item) => item.str).join(" ").trim();
        pages.push({ pageNumber: i, text });
    }

    const totalChars = pages.reduce((sum, p) => sum + p.text.length, 0);

    if (totalChars === 0) {
        throw new Error(
            "No selectable text was found in this PDF. It may be a scanned image-only document. " +
            "OCR is not supported — please use a PDF with selectable text."
        );
    }

    return { pages, totalChars, pageCount };
}

// ─── Chunking ─────────────────────────────────────────────────────────────────

/**
 * Split extracted pages into overlapping chunks.
 * Each chunk: { documentId, documentName, pageNumber, text }
 */
export function chunkPages(pages, documentId, documentName) {
    const chunks = [];

    for (const { pageNumber, text } of pages) {
        if (!text.trim()) continue;
        const pageChunks = splitText(text, CHUNK_SIZE, CHUNK_OVERLAP);
        for (const chunkText of pageChunks) {
            if (chunkText.trim()) {
                chunks.push({ documentId, documentName, pageNumber, text: chunkText });
            }
        }
    }

    return chunks;
}

function splitText(text, size, overlap) {
    const results = [];
    let start = 0;
    while (start < text.length) {
        let end = Math.min(start + size, text.length);
        // Snap to sentence boundary within last 100 chars
        if (end < text.length) {
            for (let i = end - 1; i >= Math.max(end - 100, start + 1); i--) {
                const c = text[i];
                if (c === "\n" || c === "." || c === "?" || c === "!") {
                    end = i + 1;
                    break;
                }
            }
        }
        const chunk = text.slice(start, end).trim();
        if (chunk) results.push(chunk);
        if (end >= text.length) break;
        const next = end - overlap;
        start = next > start ? next : start + 1;
    }
    return results;
}

// ─── BM25 Retrieval ───────────────────────────────────────────────────────────

function tokenize(text) {
    return text
        .toLowerCase()
        .replace(/[^a-z0-9\s]/g, " ")
        .split(/\s+/)
        .filter(Boolean);
}

const STOP_WORDS = new Set([
    "a","an","the","is","it","in","on","at","to","of","and","or","for",
    "with","this","that","are","was","were","be","been","have","has","had",
    "do","does","did","will","would","could","should","may","might","shall",
    "not","no","but","by","from","as","if","so","up","out","about","into",
    "than","then","when","where","who","which","what","how","all","any",
    "each","more","also","its","their","they","we","you","he","she","i",
]);

function getTerms(text) {
    return tokenize(text).filter((t) => !STOP_WORDS.has(t));
}

/**
 * BM25 ranking of chunks against a query.
 * Returns top-K chunks sorted by relevance.
 */
export function retrieveChunks(query, chunks) {
    if (!chunks.length) return [];

    const queryTerms = getTerms(query);
    if (!queryTerms.length) return chunks.slice(0, TOP_K);

    // Build IDF
    const df = {};
    for (const chunk of chunks) {
        const terms = new Set(getTerms(chunk.text));
        for (const t of terms) df[t] = (df[t] ?? 0) + 1;
    }
    const N = chunks.length;
    const idf = (t) => Math.log((N - (df[t] ?? 0) + 0.5) / ((df[t] ?? 0) + 0.5) + 1);

    const k1 = 1.5;
    const b = 0.75;
    const avgLen = chunks.reduce((s, c) => s + getTerms(c.text).length, 0) / N;

    const scored = chunks.map((chunk) => {
        const terms = getTerms(chunk.text);
        const len = terms.length;
        const tf = {};
        for (const t of terms) tf[t] = (tf[t] ?? 0) + 1;

        let score = 0;
        for (const qt of queryTerms) {
            const f = tf[qt] ?? 0;
            if (f === 0) continue;
            const num = f * (k1 + 1);
            const den = f + k1 * (1 - b + b * (len / avgLen));
            score += idf(qt) * (num / den);
        }
        return { chunk, score };
    });

    return scored
        .filter((s) => s.score > 0)
        .sort((a, b) => b.score - a.score)
        .slice(0, TOP_K)
        .map((s) => s.chunk);
}
