package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Côté commande : un sujet, son créateur et son statut. */
@Getter
@Setter
@Entity
@Table(name = "cmd_creator_topic")
public class CommandCreatorTopicJpaEntity {

    @Id
    @Column(name = "topic_id", nullable = false)
    private String topicId;

    @Column(name = "creator_id", nullable = false)
    private String creatorId;

    @Column(name = "status", nullable = false)
    private String status;
}
