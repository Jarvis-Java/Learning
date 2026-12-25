package com.amit.aiassistant.controller;

import com.amit.aiassistant.dto.DocumentIngestResponse;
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

    public KnowledgeController(DocumentService documents, KnowledgeService knowledge) {
        this.documents = documents;
        this.knowledge = knowledge;
    }

    @PostMapping("/text")
    public DocumentIngestResponse ingestText(@Valid @RequestBody TextIngestRequest request,
                                              Authentication authentication) {
        int count = documents.ingestText(authentication.getName(), request.source(), request.text());
        return new DocumentIngestResponse(request.source(), count, "INGESTED");
    }

    @PostMapping(value = "/pdf", consumes = "multipart/form-data")
    public DocumentIngestResponse ingestPdf(@RequestPart("file") MultipartFile file,
                                             Authentication authentication) throws IOException {
        int count = documents.ingestPdf(authentication.getName(), file);
        return new DocumentIngestResponse(file.getOriginalFilename(), count, "INGESTED");
    }

    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam @NotBlank @Size(max = 2000) String query,
                                     @RequestParam(defaultValue = "5") int topK,
                                     Authentication authentication) {
        List<Document> matches = knowledge.search(authentication.getName(), query, topK);
        return matches.stream().map(d -> new SearchResult(d.getText(), d.getMetadata())).toList();
    }

    public record TextIngestRequest(
            @NotBlank @Size(max = 200) String source,
            @NotBlank @Size(max = 200000) String text) { }

    public record SearchResult(String content, Map<String, Object> metadata) { }
}
