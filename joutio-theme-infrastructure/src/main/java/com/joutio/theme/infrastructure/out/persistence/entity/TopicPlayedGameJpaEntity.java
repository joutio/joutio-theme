package com.joutio.theme.infrastructure.out.persistence.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Une partie créée sur un sujet, datée de sa création. */
@Getter
@Setter
@Entity
@Table(name = "topic_played_game")
public class TopicPlayedGameJpaEntity {

    @Id
    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "played_at", nullable = false)
    private Instant playedAt;
}
