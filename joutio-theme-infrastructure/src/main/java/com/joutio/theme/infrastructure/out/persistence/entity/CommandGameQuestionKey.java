package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record CommandGameQuestionKey(
        @Column(name = "game_id", nullable = false) String gameId,
        @Column(name = "question_id", nullable = false) String questionId) implements Serializable {
}
