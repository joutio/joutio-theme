package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.model.TopicFollow;

import java.util.List;
import java.util.Optional;

/** Port sortant - les suivis de sujets, read model de {@code TopicFollowAggregate}. */
public interface TopicFollowRepositoryPort {

    void save(TopicFollow follow);

    Optional<TopicFollow> findById(String topicId, String userId);

    /** Les suivis en cours du joueur, les plus récents d'abord. */
    List<TopicFollow> findFollowedBy(String userId, int limit);
}
