package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : un membre de l'équipe d'un sujet et son rôle (le créateur y figure avec le rôle {@code CREATOR}). */
@Getter
@Setter
@Entity
@Table(name = "cmd_topic_member")
public class CommandTopicMemberJpaEntity {

    @EmbeddedId
    private CommandTopicMemberKey id;

    @Column(name = "role", nullable = false)
    private String role;
}
