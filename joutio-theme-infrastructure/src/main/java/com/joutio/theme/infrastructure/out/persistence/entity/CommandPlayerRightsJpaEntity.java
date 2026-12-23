package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : les droits d'un joueur (plan et rôle d'administrateur), recopiés d'identity. */
@Getter
@Setter
@Entity
@Table(name = "cmd_player_rights")
public class CommandPlayerRightsJpaEntity {

    @Id
    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "plan", nullable = false)
    private String plan;

    @Column(name = "staff", nullable = false)
    private boolean staff;
}
