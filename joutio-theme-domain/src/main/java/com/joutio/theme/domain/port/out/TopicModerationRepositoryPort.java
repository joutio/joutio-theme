package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.model.TopicModeration;

import java.util.Optional;

/** Port sortant - ce qui attend l'équipe de chaque sujet, read model de {@code TopicModerationAggregate}. */
public interface TopicModerationRepositoryPort {

    void save(TopicModeration moderation);

    Optional<TopicModeration> findById(String topicId);
}
