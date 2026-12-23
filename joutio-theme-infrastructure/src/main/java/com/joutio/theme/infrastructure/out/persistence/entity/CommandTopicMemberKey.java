package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record CommandTopicMemberKey(
        @Column(name = "topic_id", nullable = false) String topicId,
        @Column(name = "player_id", nullable = false) String playerId) implements Serializable {
}
