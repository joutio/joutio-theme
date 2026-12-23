package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Les droits d'un joueur (plan et rôle d'administrateur), recopiés d'identity, pour les requêtes. */
@Getter
@Setter
@Entity
@Table(name = "player_rights")
public class PlayerRightsJpaEntity {

    @Id
    @Column(name = "player_id", nullable = false)
    private String playerId;

    @Column(name = "plan", nullable = false)
    private String plan;

    @Column(name = "staff", nullable = false)
    private boolean staff;
}
