package com.joutio.theme.infrastructure.out.persistence.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Les signalements d'une question, recomptés depuis {@code question_report} à chaque fait du fil. */
@Getter
@Setter
@Entity
@Table(name = "question_report_count")
public class QuestionReportCountJpaEntity {

    @Id
    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "open_reports", nullable = false)
    private int openReports;

    @Column(name = "total_reports", nullable = false)
    private int totalReports;

    @Column(name = "last_reported_at")
    private Instant lastReportedAt;
}
