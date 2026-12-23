package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.microservice.core.domain.model.search.FieldType;
import com.joutio.microservice.core.domain.model.search.Searchable;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Les colonnes d'une question, communes à la table {@code question} et à la vue {@code question_editor}. */
@Getter
@Setter
@MappedSuperclass
public abstract class QuestionColumns {

    @Id
    @Searchable(type = FieldType.STRING)
    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Searchable(type = FieldType.STRING)
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    /** Un contenu par langue. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "contents", nullable = false, columnDefinition = "jsonb")
    private List<QuestionContentJson> contents = new ArrayList<>();

    /** Les énoncés normalisés ({@code TextQuery.normalize}), parcourus par la saisie libre d'une recherche. */
    @Searchable(type = FieldType.STRING, text = true)
    @Column(name = "search_text", nullable = false, columnDefinition = "text")
    private String searchText;

    /** L'énoncé français normalisé ({@code TextQuery.normalize}) : clé du tri alphabétique. */
    @Searchable(type = FieldType.STRING)
    @Column(name = "text_fr", nullable = false, columnDefinition = "text")
    private String textFr;

    /** Un contenu anglais existe. */
    @Searchable(type = FieldType.BOOLEAN)
    @Column(name = "translated", nullable = false)
    private boolean translated;

    @Column(name = "image_url", length = 1024)
    private String imageUrl;

    @Column(name = "correct_answer", nullable = false, length = 1)
    private String correctAnswer;

    @Searchable(type = FieldType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Searchable(type = FieldType.STRING)
    @Column(name = "difficulty", length = 16)
    private String difficulty;

    @Searchable(type = FieldType.STRING)
    @Column(name = "creator_id", nullable = false)
    private String creatorId;

    @Column(name = "updated_by", nullable = false)
    private String updatedBy;

    @Searchable(type = FieldType.DATE)
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Searchable(type = FieldType.DATE)
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Column(name = "suspension_reason", length = 40)
    private String suspensionReason;

    @Column(name = "suspension_note", length = 500)
    private String suspensionNote;

    @Column(name = "suspended_at")
    private Instant suspendedAt;

    @Column(name = "suspended_by")
    private String suspendedBy;

    @Column(name = "reinstated_at")
    private Instant reinstatedAt;

    @Column(name = "archive_note", length = 500)
    private String archiveNote;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "archived_by")
    private String archivedBy;

    @Column(name = "restored_at")
    private Instant restoredAt;

    @Column(name = "version", nullable = false)
    private long version;
}
