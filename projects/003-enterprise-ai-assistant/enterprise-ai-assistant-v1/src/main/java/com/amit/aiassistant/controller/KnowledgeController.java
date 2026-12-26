package com.amit.aiassistant.controller;

import com.amit.aiassistant.knowledge.KnowledgeDocumentView;
import com.amit.aiassistant.knowledge.KnowledgeGovernanceService;
import com.amit.aiassistant.knowledge.KnowledgeSubmissionRequest;
import com.amit.aiassistant.service.DocumentService;
import com.amit.aiassistant.service.KnowledgeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.ai.document.Document;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {
    private final DocumentService documents;
    private final KnowledgeService knowledge;
    private final KnowledgeGovernanceService governance;

    public KnowledgeController(DocumentService documents, KnowledgeService knowledge,
                               KnowledgeGovernanceService governance) {
        this.documents = documents;
        this.knowledge = knowledge;
        this.governance = governance;
    }

    @PostMapping("/text")
    public KnowledgeDocumentView ingestText(@Valid @RequestBody KnowledgeSubmissionRequest request,
                                             Authentication authentication) {
        return governance.submit(authentication.getName(), request.source(), request.text(), "text/plain");
    }

    @PostMapping(value = "/pdf", consumes = "multipart/form-data")
    public KnowledgeDocumentView ingestPdf(@RequestPart("file") MultipartFile file,
                                            Authentication authentication) throws IOException {
        DocumentService.ExtractedPdf extracted = documents.extractPdf(file);
        return governance.submit(authentication.getName(), extracted.source(), extracted.text(), "application/pdf");
    }

    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam @NotBlank @Size(max = 2000) String query,
                                     @RequestParam(defaultValue = "5") int topK,
                                     Authentication authentication) {
        List<Document> matches = knowledge.search(authentication.getName(), query, topK);
        return matches.stream().map(d -> new SearchResult(d.getText(), d.getMetadata())).toList();
    }

    public record SearchResult(String content, Map<String, Object> metadata) { }
}
