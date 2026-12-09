package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Version;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Ce qui attend l'équipe d'un sujet ({@code TopicModeration}) ; sa version est celle de la ligne. */
@Getter
@Setter
@Entity
@Table(name = "topic_moderation")
public class TopicModerationJpaEntity {

    @Id
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "pending_questions", nullable = false)
    private int pendingQuestions;

    @Column(name = "reported_questions", nullable = false)
    private int reportedQuestions;

    @Column(name = "suspended_questions", nullable = false)
    private int suspendedQuestions;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
