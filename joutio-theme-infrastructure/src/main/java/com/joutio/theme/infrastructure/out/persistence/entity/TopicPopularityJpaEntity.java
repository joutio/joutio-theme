package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Version;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Popularité d'un sujet ({@code TopicPopularity}), recomptée depuis ses sources ; sa version est celle de la ligne. */
@Getter
@Setter
@Entity
@Table(name = "topic_popularity")
public class TopicPopularityJpaEntity {

    @Id
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "followers", nullable = false)
    private int followers;

    @Column(name = "games", nullable = false)
    private int games;

    @Column(name = "approved_questions", nullable = false)
    private int approvedQuestions;

    @Column(name = "fresh_at")
    private Instant freshAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;
}
