package com.example.opsinsight.service.rag;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

/**
 * Extracts plain text from PDF, DOCX, and TXT files.
 */
@Service
public class TextExtractionService {

    private static final Logger log = LoggerFactory.getLogger(TextExtractionService.class);

    /**
     * Extract text from a file on disk based on its content type.
     *
     * @param filePath    path to the stored file
     * @param contentType MIME type
     * @return extracted plain text (never null, may be empty)
     */
    public String extractText(Path filePath, String contentType) throws IOException {
        String lower = contentType == null ? "" : contentType.toLowerCase();

        if (lower.contains("pdf")) {
            return extractFromPdf(filePath);
        } else if (lower.contains("word") || lower.contains("officedocument.wordprocessingml")) {
            return extractFromDocx(filePath);
        } else if (lower.contains("text") || lower.contains("txt")) {
            return extractFromTxt(filePath);
        } else {
            // Fallback: try plain text
            log.warn("Unknown content type '{}', attempting plain-text extraction", contentType);
            return extractFromTxt(filePath);
        }
    }

    private String extractFromPdf(Path filePath) throws IOException {
        try (PDDocument document = Loader.loadPDF(filePath.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            log.info("Extracted {} chars from PDF '{}'", text.length(), filePath.getFileName());
            return text;
        }
    }

    private String extractFromDocx(Path filePath) throws IOException {
        try (InputStream is = Files.newInputStream(filePath);
                XWPFDocument doc = new XWPFDocument(is)) {
            String text = doc.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .collect(Collectors.joining("\n"));
            log.info("Extracted {} chars from DOCX '{}'", text.length(), filePath.getFileName());
            return text;
        }
    }

    private String extractFromTxt(Path filePath) throws IOException {
        String text = Files.readString(filePath, StandardCharsets.UTF_8);
        log.info("Read {} chars from TXT '{}'", text.length(), filePath.getFileName());
        return text;
    }

    /**
     * Clean extracted text: collapse excessive whitespace, remove control
     * characters.
     */
    public String cleanText(String raw) {
        if (raw == null || raw.isBlank())
            return "";
        // Remove null bytes and other control characters (keep newlines/tabs)
        String cleaned = raw.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");
        // Collapse runs of 3+ blank lines into two
        cleaned = cleaned.replaceAll("(\r?\n){3,}", "\n\n");
        // Collapse runs of spaces/tabs (but not newlines)
        cleaned = cleaned.replaceAll("[ \\t]{2,}", " ");
        return cleaned.strip();
    }
}
