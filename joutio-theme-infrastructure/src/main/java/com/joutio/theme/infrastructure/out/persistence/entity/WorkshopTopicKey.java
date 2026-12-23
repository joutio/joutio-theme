package com.joutio.theme.infrastructure.out.persistence.entity;

import java.io.Serializable;
import java.util.Objects;

/** Clé composite de {@link WorkshopTopicJpaEntity} : le sujet et le membre. */
public class WorkshopTopicKey implements Serializable {

    private String topicId;
    private String memberId;

    public WorkshopTopicKey() {
    }

    public WorkshopTopicKey(String topicId, String memberId) {
        this.topicId = topicId;
        this.memberId = memberId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WorkshopTopicKey that
                && Objects.equals(topicId, that.topicId)
                && Objects.equals(memberId, that.memberId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(topicId, memberId);
    }
}
