package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Le suivi d'un sujet par un joueur ({@code TopicFollowAggregate}) : la ligne reste après « ne plus suivre », avec
 * {@code followed} à faux. Source de la ressource {@code topic-follow}, de la liste des sujets suivis et du filtre
 * « suivis » du catalogue.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "topic_follower_ref")
public class TopicFollowerRefEntity {

    @EmbeddedId
    private TopicFollowerRefId id;

    @Column(name = "followed", nullable = false)
    private boolean followed;

    /** Dernier suivi ou dernier abandon : ordre de la liste des sujets suivis. */
    @Column(name = "followed_at", nullable = false)
    private Instant followedAt;

    @Column(name = "version", nullable = false)
    private long version;
}
