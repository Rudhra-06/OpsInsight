package com.example.opsinsight.service.rag;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TextExtractionServiceTest {

    @TempDir
    Path tempDir;

    private final TextExtractionService service = new TextExtractionService();

    @Test
    void extractsPlainTextFiles() throws IOException {
        Path file = tempDir.resolve("source.txt");
        Files.writeString(file, "TXT extraction works.");

        assertTrue(service.extractText(file, "text/plain").contains("TXT extraction works."));
    }

    @Test
    void extractsDocxFiles() throws IOException {
        Path file = tempDir.resolve("source.docx");
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("DOCX extraction works.");
            try (var output = Files.newOutputStream(file)) {
                document.write(output);
            }
        }

        assertTrue(service.extractText(file,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .contains("DOCX extraction works."));
    }

    @Test
    void extractsPdfFiles() throws IOException {
        Path file = tempDir.resolve("source.pdf");
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(25, 700);
                content.showText("PDF extraction works.");
                content.endText();
            }
            document.save(file.toFile());
        }

        assertTrue(service.extractText(file, "application/pdf").contains("PDF extraction works."));
    }
}
