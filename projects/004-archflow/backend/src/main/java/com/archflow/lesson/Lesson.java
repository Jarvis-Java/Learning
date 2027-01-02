package com.archflow.lesson;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lessons")
public class Lesson {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 120)
    private String slug;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 500)
    private String summary;
    @Column(nullable = false, length = 40)
    private String category;
    @Column(nullable = false, length = 30)
    private String level;
    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scene_config", nullable = false, columnDefinition = "jsonb")
    private JsonNode sceneConfig;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Lesson() {}
    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getCategory() { return category; }
    public String getLevel() { return level; }
    public int getDurationMinutes() { return durationMinutes; }
    public JsonNode getSceneConfig() { return sceneConfig; }
    public Instant getCreatedAt() { return createdAt; }
}
