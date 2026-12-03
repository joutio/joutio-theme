package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** La popularité d'un sujet ({@code TopicPopularityAggregate}) : ressource {@code topic-popularity} et tris du catalogue. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "topic_popularity")
public class TopicPopularityEntity {

    @Id
    @Column(name = "topic_id", length = 255, nullable = false)
    private String topicId;

    @Column(name = "followers", nullable = false)
    private int followers;

    @Column(name = "games", nullable = false)
    private int games;

    @Column(name = "approved_questions", nullable = false)
    private int approvedQuestions;

    @Column(name = "fresh_at")
    private Instant freshAt;

    @Column(name = "version", nullable = false)
    private long version;
}
