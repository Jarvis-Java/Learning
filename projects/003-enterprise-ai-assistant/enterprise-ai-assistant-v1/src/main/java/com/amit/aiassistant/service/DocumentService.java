package com.amit.aiassistant.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.Map;

@Service
public class DocumentService {
    private final KnowledgeService knowledgeService;
    private final long maxBytes;
    public DocumentService(KnowledgeService knowledgeService,
            @Value("${app.documents.max-upload-bytes:10485760}") long maxBytes) {
        this.knowledgeService=knowledgeService; this.maxBytes=maxBytes;
    }
    public int ingestText(String source,String text) {
        if(text==null || text.isBlank()) throw new IllegalArgumentException("Document text must not be blank");
        return knowledgeService.ingest(source,text,Map.of("contentType","text/plain"));
    }
    public int ingestPdf(MultipartFile file) throws IOException {
        if(file.isEmpty()) throw new IllegalArgumentException("PDF file is empty");
        if(file.getSize()>maxBytes) throw new IllegalArgumentException("PDF exceeds upload size limit");
        String name=file.getOriginalFilename()==null?"uploaded.pdf":file.getOriginalFilename();
        if(!name.toLowerCase().endsWith(".pdf")) throw new IllegalArgumentException("Only PDF files are supported");
        try(PDDocument pdf=Loader.loadPDF(file.getBytes())) {
            String text=new PDFTextStripper().getText(pdf);
            if(text.isBlank()) throw new IllegalArgumentException("No extractable text found in PDF");
            return knowledgeService.ingest(name,text,Map.of("contentType","application/pdf","pages",pdf.getNumberOfPages()));
        }
    }
}
