package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Ce qui attend l'équipe d'un sujet ({@code TopicModerationAggregate}) : ressource {@code topic-moderation}. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "topic_moderation")
public class TopicModerationEntity {

    @Id
    @Column(name = "topic_id", length = 255, nullable = false)
    private String topicId;

    @Column(name = "pending_questions", nullable = false)
    private int pendingQuestions;

    @Column(name = "reported_questions", nullable = false)
    private int reportedQuestions;

    @Column(name = "suspended_questions", nullable = false)
    private int suspendedQuestions;

    @Column(name = "version", nullable = false)
    private long version;
}
