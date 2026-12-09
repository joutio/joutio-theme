package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Un sujet dont le seed ne complète plus le contenu (décision éditoriale). */
@Getter
@Setter
@Entity
@Table(name = "topic_seed_lock")
public class TopicSeedLockJpaEntity {

    @Id
    @Column(name = "topic_id", nullable = false)
    private String topicId;
}
