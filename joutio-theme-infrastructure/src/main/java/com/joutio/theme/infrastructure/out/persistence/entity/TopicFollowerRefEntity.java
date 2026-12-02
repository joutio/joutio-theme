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
 * Les suivis de sujets (clé naturelle), read model de {@code TopicFollowAggregate} : source du compteur
 * {@code topic_entry.followers_counter}, de la ressource {@code followed-topics} et du filtre « suivis » du catalogue.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "topic_follower_ref")
public class TopicFollowerRefEntity {

    @EmbeddedId
    private TopicFollowerRefId id;

    /** Début du suivi : ordre de la ressource {@code followed-topics}. */
    @Column(name = "followed_at", nullable = false)
    private Instant followedAt;

    public TopicFollowerRefEntity(TopicFollowerRefId id, Instant followedAt) {
        this.id = id;
        this.followedAt = followedAt;
    }
}
