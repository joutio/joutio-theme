package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : un joueur humain assis à une partie. */
@Getter
@Setter
@Entity
@Table(name = "cmd_game_seat")
public class CommandGameSeatJpaEntity {

    @EmbeddedId
    private CommandGameSeatKey id;
}
