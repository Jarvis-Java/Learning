package com.amit.aiassistant.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Locale;

@Service
public class DocumentService {
    private final KnowledgeService knowledgeService;
    private final long maxBytes;

    public DocumentService(KnowledgeService knowledgeService,
            @Value("${app.documents.max-upload-bytes:10485760}") long maxBytes) {
        this.knowledgeService = knowledgeService;
        this.maxBytes = maxBytes;
    }

    public int ingestText(String owner, String source, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Document text must not be blank");
        }
        return knowledgeService.ingest(owner, source, text, Map.of("contentType", "text/plain"));
    }

    public int ingestPdf(String owner, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file is empty");
        }
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("PDF exceeds upload size limit");
        }

        String originalName = file.getOriginalFilename();
        String name = originalName == null ? "uploaded.pdf" : originalName;
        // Never use a client filename as a filesystem path. It is metadata only.
        if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are supported");
        }

        try (PDDocument pdf = Loader.loadPDF(file.getBytes())) {
            if (pdf.isEncrypted()) {
                throw new IllegalArgumentException("Encrypted PDFs are not supported");
            }
            String text = new PDFTextStripper().getText(pdf);
            if (text.isBlank()) {
                throw new IllegalArgumentException("No extractable text found in PDF");
            }
            return knowledgeService.ingest(owner, name, text,
                    Map.of("contentType", "application/pdf", "pages", pdf.getNumberOfPages()));
        }
    }
}
