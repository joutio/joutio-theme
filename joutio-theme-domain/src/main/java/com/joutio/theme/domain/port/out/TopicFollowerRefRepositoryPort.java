package com.joutio.theme.domain.port.out;

import java.time.Instant;
import java.util.List;

/**
 * Port sortant - les suivis de sujets (clé naturelle {@code topicId + userId}), read model de
 * {@code TopicFollowAggregate}.
 *
 * <p>Source du compteur {@code Topic.followersCounter}, de la ressource {@code followed-topics} et du filtre
 * « suivis » du catalogue : l'opération est
 * idempotente (upsert/delete par clé) et donc rejouable sans dérive.</p>
 */
public interface TopicFollowerRefRepositoryPort {

    void add(String topicId, String userId, Instant followedAt);

    void remove(String topicId, String userId);

    int countByTopicId(String topicId);

    /** Les sujets suivis par le joueur, les plus récemment suivis d'abord. */
    List<String> topicIdsFollowedBy(String userId, int limit);
}
