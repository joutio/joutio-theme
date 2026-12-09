package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.EmbeddedId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Un abonné d'un sujet, recopié des suivis du joueur. */
@Getter
@Setter
@Entity
@Table(name = "topic_follower")
public class TopicFollowerJpaEntity {

    @EmbeddedId
    private TopicFollowerKey id;
}
