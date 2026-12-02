package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Parties connues par thème (clé naturelle {@code game_id}). Source du recalcul de
 * {@code topic_entry.games_counter} (idempotent/rejouable) et du tri {@code TRENDING}.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "topic_played_game_ref")
public class TopicPlayedGameRefEntity {

    @Id
    @Column(name = "game_id", length = 255, nullable = false)
    private String gameId;

    @Column(name = "topic_id", length = 255, nullable = false)
    private String topicId;

    /** Création de la partie : fenêtre du tri « En ce moment » ({@code TRENDING}). */
    @Column(name = "played_at", nullable = false)
    private Instant playedAt;

    public TopicPlayedGameRefEntity(String gameId, String topicId, Instant playedAt) {
        this.gameId = gameId;
        this.topicId = topicId;
        this.playedAt = playedAt;
    }
}
