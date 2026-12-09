package com.joutio.theme.infrastructure.out.persistence.entity;

import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Read model d'un signalement ({@code QuestionReport}) ; {@code version} est la séquence du fil de sa question. */
@Getter
@Setter
@Entity
@Table(name = "question_report")
public class QuestionReportJpaEntity {

    @Id
    @Column(name = "report_id", nullable = false)
    private String reportId;

    @Column(name = "thread_id", nullable = false)
    private String threadId;

    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "reporter_id", nullable = false)
    private String reporterId;

    @Column(name = "game_id")
    private String gameId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb")
    private Set<QuestionReportReason> reasons = new LinkedHashSet<>();

    @Column(name = "comment", length = 500)
    private String comment;

    @Column(name = "language", nullable = false, length = 5)
    private String language;

    /** Le contenu de la question tel que joué au moment du signalement. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "snapshot", nullable = false, columnDefinition = "jsonb")
    private QuestionReportSnapshot snapshot;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    @Column(name = "version", nullable = false)
    private long version;
}
