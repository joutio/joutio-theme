package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : une partie de game, terminée ou non. */
@Getter
@Setter
@Entity
@Table(name = "cmd_game")
public class CommandGameJpaEntity {

    @Id
    @Column(name = "game_id", nullable = false)
    private String gameId;

    @Column(name = "finished", nullable = false)
    private boolean finished;
}
