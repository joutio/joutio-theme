package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record CommandGameSeatKey(
        @Column(name = "game_id", nullable = false) String gameId,
        @Column(name = "player_id", nullable = false) String playerId) implements Serializable {
}
