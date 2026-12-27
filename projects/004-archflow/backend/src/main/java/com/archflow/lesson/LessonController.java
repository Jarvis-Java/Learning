package com.archflow.lesson;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
public class LessonController {
    private final LessonRepository repository;
    public LessonController(LessonRepository repository) { this.repository = repository; }

    @GetMapping
    public List<LessonSummary> list() {
        return repository.findAll().stream().map(LessonSummary::from).toList();
    }

    @GetMapping("/{slug}")
    public LessonDetail getBySlug(@PathVariable String slug) {
        Lesson lesson = repository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lesson not found: " + slug));
        return LessonDetail.from(lesson);
    }

    public record LessonSummary(UUID id, String slug, String title, String summary,
                                String category, String level, int durationMinutes) {
        static LessonSummary from(Lesson l) { return new LessonSummary(l.getId(), l.getSlug(), l.getTitle(), l.getSummary(), l.getCategory(), l.getLevel(), l.getDurationMinutes()); }
    }
    public record LessonDetail(UUID id, String slug, String title, String summary,
                               String category, String level, int durationMinutes, Object scene) {
        static LessonDetail from(Lesson l) { return new LessonDetail(l.getId(), l.getSlug(), l.getTitle(), l.getSummary(), l.getCategory(), l.getLevel(), l.getDurationMinutes(), l.getSceneConfig()); }
    }
}
