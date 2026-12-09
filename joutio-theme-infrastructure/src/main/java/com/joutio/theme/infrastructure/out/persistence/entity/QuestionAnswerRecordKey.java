package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record QuestionAnswerRecordKey(
        @Column(name = "game_id", nullable = false) String gameId,
        @Column(name = "round", nullable = false, length = 32) String round,
        @Column(name = "player_id", nullable = false) String playerId) implements Serializable {
}
